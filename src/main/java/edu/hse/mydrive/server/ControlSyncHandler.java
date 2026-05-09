package edu.hse.mydrive.server;

import edu.hse.mydrive.common.FileScanner;
import edu.hse.mydrive.common.ProtocolMessage;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ControlSyncHandler extends SimpleChannelInboundHandler<ProtocolMessage> {
    private final ServerContext context;
    private final String userId;

    public ControlSyncHandler(ServerContext context, String userId) {
        this.context = context;
        this.userId = userId;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ProtocolMessage msg) throws Exception {
        if (!"FILE_LIST".equals(msg.type) || msg.files == null) {
            return;
        }
        Path userDir = context.userDir(userId);
        List<ProtocolMessage.FileMeta> local = FileScanner.scanFlat(userDir);
        Map<String, ProtocolMessage.FileMeta> byName = new HashMap<>();
        for (ProtocolMessage.FileMeta f : local) {
            byName.put(f.name, f);
        }
        Set<String> clientNames = new HashSet<>();
        List<ProtocolMessage.FileMeta> needUpload = new ArrayList<>();
        for (ProtocolMessage.FileMeta clientFile : msg.files) {
            clientNames.add(clientFile.name);
            ProtocolMessage.FileMeta srv = byName.get(clientFile.name);
            if (srv == null || srv.size != clientFile.size || !srv.checksum.equals(clientFile.checksum)) {
                needUpload.add(clientFile);
            }
        }
        // To keep an exact flat-directory mirror on server, remove stale files.
        for (ProtocolMessage.FileMeta serverFile : local) {
            if (!clientNames.contains(serverFile.name)) {
                Files.deleteIfExists(userDir.resolve(serverFile.name));
            }
        }
        ProtocolMessage plan = new ProtocolMessage();
        plan.type = "SYNC_PLAN";
        plan.files = needUpload;
        ctx.writeAndFlush(plan);
    }
}
