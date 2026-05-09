package edu.hse.mydrive.client;

import edu.hse.mydrive.common.ConfigUtils;
import edu.hse.mydrive.common.FileScanner;
import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class ClientMain {
    private ClientMain() {
    }

    public static void run(String configPath) throws Exception {
        Properties p = ConfigUtils.load(configPath);
        String host = p.getProperty("serverHost", "127.0.0.1");
        int port = Integer.parseInt(p.getProperty("serverPort", "9090"));
        String userId = p.getProperty("userId", "default-user");
        Path syncDir = Path.of(p.getProperty("syncDir", "client-files")).toAbsolutePath();
        int requestedConn = Integer.parseInt(p.getProperty("maxConnections", "4"));
        int maxConn = Math.max(1, Math.min(32, requestedConn));
        boolean dma = Boolean.parseBoolean(p.getProperty("useDma", "false"));
        if (maxConn != requestedConn) {
            System.out.println("maxConnections adjusted to allowed range [1..32]: " + maxConn);
        }

        List<ProtocolMessage.FileMeta> files = FileScanner.scanFlat(syncDir);
        List<ProtocolMessage.FileMeta> toUpload = fetchSyncPlan(host, port, userId, files);
        if (toUpload.isEmpty()) {
            System.out.println("Everything already synchronized.");
            return;
        }

        EventLoopGroup group = new NioEventLoopGroup(Math.max(2, maxConn));
        try {
            ExecutorService pool = Executors.newFixedThreadPool(maxConn);
            List<Future<?>> futures = new ArrayList<>();
            for (ProtocolMessage.FileMeta meta : toUpload) {
                futures.add(pool.submit(() -> uploadOne(group, host, port, userId, syncDir, meta, dma)));
            }
            for (Future<?> future : futures) {
                future.get();
            }
            pool.shutdown();
        } finally {
            group.shutdownGracefully().sync();
        }
        System.out.println("Synchronization finished: uploaded " + toUpload.size() + " file(s).");
    }

    private static List<ProtocolMessage.FileMeta> fetchSyncPlan(
            String host, int port, String userId, List<ProtocolMessage.FileMeta> localFiles) throws Exception {
        EventLoopGroup group = new NioEventLoopGroup(1);
        try {
            ControlClientHandler handler = new ControlClientHandler(userId, localFiles);
            Bootstrap b = new Bootstrap();
            b.group(group)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline().addLast(new edu.hse.mydrive.common.JsonCodec.Decoder());
                            ch.pipeline().addLast(new edu.hse.mydrive.common.JsonCodec.Encoder());
                            ch.pipeline().addLast(handler);
                        }
                    });
            Channel ch = b.connect(host, port).sync().channel();
            handler.awaitPlan();
            ch.close().sync();
            return handler.plan();
        } finally {
            group.shutdownGracefully().sync();
        }
    }

    private static void uploadOne(
            EventLoopGroup group,
            String host,
            int port,
            String userId,
            Path syncDir,
            ProtocolMessage.FileMeta fileMeta,
            boolean dma) {
        try {
            Bootstrap b = new Bootstrap();
            DataUploadClientHandler handler = new DataUploadClientHandler(userId, syncDir, fileMeta, dma);
            b.group(group)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline().addLast(new edu.hse.mydrive.common.JsonCodec.Decoder());
                            ch.pipeline().addLast(new edu.hse.mydrive.common.JsonCodec.Encoder());
                            ch.pipeline().addLast(handler);
                        }
                    });
            Channel channel = b.connect(host, port).sync().channel();
            channel.closeFuture().sync();
        } catch (Exception e) {
            throw new RuntimeException("Upload failed for " + fileMeta.name, e);
        }
    }
}
