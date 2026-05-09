package edu.hse.mydrive.server;

import edu.hse.mydrive.common.ConfigUtils;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import java.nio.file.Path;
import java.util.Properties;

public final class ServerMain {
    private ServerMain() {
    }

    public static void run(String configPath) throws Exception {
        Properties p = ConfigUtils.load(configPath);
        int port = Integer.parseInt(p.getProperty("port", "9090"));
        Path storageRoot = Path.of(p.getProperty("storageRoot", "server-storage")).toAbsolutePath();

        EventLoopGroup boss = new NioEventLoopGroup(1);
        EventLoopGroup worker = new NioEventLoopGroup();
        ServerContext context = new ServerContext(storageRoot);
        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(boss, worker)
                    .channel(NioServerSocketChannel.class)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();
                            pipeline.addLast(new edu.hse.mydrive.common.JsonCodec.Decoder());
                            pipeline.addLast(new edu.hse.mydrive.common.JsonCodec.Encoder());
                            pipeline.addLast(new ConnectionModeHandler(context));
                        }
                    });
            ChannelFuture f = b.bind(port).sync();
            System.out.println("Server started on port " + port + ", storage: " + storageRoot);
            f.channel().closeFuture().sync();
        } finally {
            worker.shutdownGracefully().sync();
            boss.shutdownGracefully().sync();
        }
    }
}
