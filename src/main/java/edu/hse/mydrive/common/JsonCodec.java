package edu.hse.mydrive.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.MessageToByteEncoder;
import java.util.List;

public final class JsonCodec {
    private JsonCodec() {
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static final class Decoder extends ByteToMessageDecoder {
        @Override
        protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
            if (in.readableBytes() < 4) {
                return;
            }
            in.markReaderIndex();
            int len = in.readInt();
            if (len < 0 || len > 16 * 1024 * 1024) {
                ctx.close();
                return;
            }
            if (in.readableBytes() < len) {
                in.resetReaderIndex();
                return;
            }
            byte[] payload = new byte[len];
            in.readBytes(payload);
            out.add(MAPPER.readValue(payload, ProtocolMessage.class));
        }
    }

    public static final class Encoder extends MessageToByteEncoder<ProtocolMessage> {
        @Override
        protected void encode(ChannelHandlerContext ctx, ProtocolMessage msg, ByteBuf out) throws Exception {
            byte[] payload = MAPPER.writeValueAsBytes(msg);
            out.writeInt(payload.length);
            out.writeBytes(payload);
        }
    }

    public static ByteBuf encodeMessage(ProtocolMessage msg) throws Exception {
        byte[] payload = MAPPER.writeValueAsBytes(msg);
        ByteBuf out = Unpooled.buffer(4 + payload.length);
        out.writeInt(payload.length);
        out.writeBytes(payload);
        return out;
    }
}
