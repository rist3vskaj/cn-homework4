package edu.hse.mydrive.client;

import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.DefaultFileRegion;
import io.netty.handler.stream.ChunkedFile;
import io.netty.handler.stream.ChunkedWriteHandler;
import java.io.RandomAccessFile;
import java.nio.file.Path;

public final class DataUploadClientHandler extends ChannelInboundHandlerAdapter {
    private final String userId;
    private final Path syncDir;
    private final ProtocolMessage.FileMeta fileMeta;
    private final boolean dma;
    private boolean uploadStarted;

    public DataUploadClientHandler(String userId, Path syncDir, ProtocolMessage.FileMeta fileMeta, boolean dma) {
        this.userId = userId;
        this.syncDir = syncDir;
        this.fileMeta = fileMeta;
        this.dma = dma;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        ProtocolMessage hello = new ProtocolMessage();
        hello.type = "HELLO";
        hello.userId = userId;
        hello.transferMode = "DATA";
        ctx.writeAndFlush(hello);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof ProtocolMessage proto) {
            if ("HELLO_OK".equals(proto.type) && !uploadStarted) {
                uploadStarted = true;
                sendUpload(ctx);
            } else if ("UPLOAD_OK".equals(proto.type)) {
                ctx.close();
            } else if ("UPLOAD_CHECKSUM_MISMATCH".equals(proto.type)) {
                throw new IllegalStateException("Checksum mismatch for " + fileMeta.name);
            }
        } else {
            super.channelRead(ctx, msg);
        }
    }

    private void sendUpload(ChannelHandlerContext ctx) throws Exception {
        ProtocolMessage upload = new ProtocolMessage();
        upload.type = "UPLOAD";
        upload.fileName = fileMeta.name;
        upload.fileSize = fileMeta.size;
        upload.checksum = fileMeta.checksum;

        Path path = syncDir.resolve(fileMeta.name);
        ChannelFuture start = ctx.writeAndFlush(upload);
        start.sync();

        if (!ctx.pipeline().names().contains("chunkedWriter")) {
            ctx.pipeline().addLast("chunkedWriter", new ChunkedWriteHandler());
        }

        RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r");
        if (dma) {
            ChannelFuture dataFuture = ctx.writeAndFlush(new DefaultFileRegion(raf.getChannel(), 0, fileMeta.size));
            dataFuture.addListener((ChannelFutureListener) f -> raf.close());
        } else {
            ChannelFuture dataFuture = ctx.writeAndFlush(new ChunkedFile(raf, 0, fileMeta.size, 64 * 1024));
            dataFuture.addListener((ChannelFutureListener) f -> raf.close());
        }
        ctx.writeAndFlush(Unpooled.EMPTY_BUFFER);
    }
}
