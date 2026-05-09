package edu.hse.mydrive.client;

import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class ControlClientHandler extends SimpleChannelInboundHandler<ProtocolMessage> {
    private final String userId;
    private final List<ProtocolMessage.FileMeta> localFiles;
    private final CountDownLatch latch = new CountDownLatch(1);
    private volatile List<ProtocolMessage.FileMeta> plan = Collections.emptyList();

    public ControlClientHandler(String userId, List<ProtocolMessage.FileMeta> localFiles) {
        this.userId = userId;
        this.localFiles = localFiles;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        ProtocolMessage hello = new ProtocolMessage();
        hello.type = "HELLO";
        hello.userId = userId;
        hello.transferMode = "CONTROL";
        ctx.writeAndFlush(hello);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ProtocolMessage msg) {
        if ("HELLO_OK".equals(msg.type)) {
            ProtocolMessage list = new ProtocolMessage();
            list.type = "FILE_LIST";
            list.files = localFiles;
            ctx.writeAndFlush(list);
        } else if ("SYNC_PLAN".equals(msg.type)) {
            plan = msg.files == null ? Collections.emptyList() : msg.files;
            latch.countDown();
        }
    }

    public void awaitPlan() throws InterruptedException {
        if (!latch.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for sync plan");
        }
    }

    public List<ProtocolMessage.FileMeta> plan() {
        return plan;
    }
}
