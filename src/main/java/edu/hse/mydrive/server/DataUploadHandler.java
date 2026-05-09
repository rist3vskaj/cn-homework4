package edu.hse.mydrive.server;

import edu.hse.mydrive.common.HashUtils;
import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;

public final class DataUploadHandler extends SimpleChannelInboundHandler<Object> {
    private final ServerContext context;
    private final String userId;

    private long expectedBytes = -1;
    private long writtenBytes = 0;
    private String expectedChecksum;
    private Path targetPath;
    private FileChannel fileChannel;
    private boolean rawMode;

    public DataUploadHandler(ServerContext context, String userId) {
        this.context = context;
        this.userId = userId;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (!rawMode) {
            if (!(msg instanceof ProtocolMessage meta) || !"UPLOAD".equals(meta.type)) {
                return;
            }
            if (meta.fileName == null || meta.fileSize == null || meta.checksum == null) {
                ctx.close();
                return;
            }
            expectedBytes = meta.fileSize;
            expectedChecksum = meta.checksum;
            targetPath = context.userDir(userId).resolve(meta.fileName);
            fileChannel = FileChannel.open(targetPath,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);

            rawMode = true;
            if (ctx.pipeline().get(edu.hse.mydrive.common.JsonCodec.Decoder.class) != null) {
                ctx.pipeline().remove(edu.hse.mydrive.common.JsonCodec.Decoder.class);
            }
            return;
        }

        if (!(msg instanceof ByteBuf buf)) {
            return;
        }
        int readable = buf.readableBytes();
        long remaining = expectedBytes - writtenBytes;
        int toWrite = (int) Math.min(readable, remaining);
        if (toWrite > 0) {
            fileChannel.write(buf.nioBuffer(buf.readerIndex(), toWrite));
            buf.skipBytes(toWrite);
            writtenBytes += toWrite;
        }
        if (writtenBytes == expectedBytes) {
            completeUpload(ctx);
        }
    }

    private void completeUpload(ChannelHandlerContext ctx) throws Exception {
        closeChannel();
        String actual = HashUtils.sha256(targetPath);
        ProtocolMessage ack = new ProtocolMessage();
        ack.type = actual.equals(expectedChecksum) ? "UPLOAD_OK" : "UPLOAD_CHECKSUM_MISMATCH";
        ctx.writeAndFlush(edu.hse.mydrive.common.JsonCodec.encodeMessage(ack))
                .addListener(f -> ctx.close());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        closeChannel();
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        closeChannel();
        ctx.close();
    }

    private void closeChannel() throws IOException {
        if (fileChannel != null) {
            fileChannel.close();
            fileChannel = null;
        }
    }
}
