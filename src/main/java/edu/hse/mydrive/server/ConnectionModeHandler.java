package edu.hse.mydrive.server;

import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

public final class ConnectionModeHandler extends SimpleChannelInboundHandler<ProtocolMessage> {
    private final ServerContext context;

    public ConnectionModeHandler(ServerContext context) {
        this.context = context;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ProtocolMessage msg) throws Exception {
        if (!"HELLO".equals(msg.type) || msg.userId == null || msg.transferMode == null) {
            ctx.close();
            return;
        }
        if ("CONTROL".equalsIgnoreCase(msg.transferMode)) {
            ctx.pipeline().addLast(new ControlSyncHandler(context, msg.userId));
        } else if ("DATA".equalsIgnoreCase(msg.transferMode)) {
            ctx.pipeline().addLast(new DataUploadHandler(context, msg.userId));
        } else {
            ctx.close();
            return;
        }
        ProtocolMessage ok = new ProtocolMessage();
        ok.type = "HELLO_OK";
        ctx.writeAndFlush(ok);
        ctx.pipeline().remove(this);
    }
}
