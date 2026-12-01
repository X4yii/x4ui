package com.x4yi.x4ui.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.io.IOException;

public class PacketStateSync implements IMessage {
    public static final byte TYPE_INT = 0;
    public static final byte TYPE_LONG = 1;
    public static final byte TYPE_FLOAT = 2;
    public static final byte TYPE_DOUBLE = 3;
    public static final byte TYPE_BOOLEAN = 4;
    public static final byte TYPE_STRING = 5;
    public static final byte TYPE_NBT = 6;

    private String key;
    private byte type;
    private Object value;
    private boolean valid = true;

    public PacketStateSync() {}

    public PacketStateSync(String key, Object value) {
        this.key = key != null ? key : "";
        this.type = NetworkCodec.resolveStateType(value);
        this.value = this.type == TYPE_STRING
                ? (value != null ? value.toString() : "")
                : NetworkCodec.copyStateValue(value);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.key = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_STATE_KEY_LENGTH);
        if (this.key == null || !buf.isReadable()) {
            this.valid = false;
            return;
        }
        this.type = buf.readByte();
        try {
            this.value = NetworkCodec.readStateValue(buf, this.type, NetworkConfig.MAX_S2C_NBT_BYTES);
            if (this.value == null && this.type != TYPE_NBT) {
                this.valid = false;
            }
        } catch (IOException | RuntimeException e) {
            this.valid = false;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkCodec.writeBoundedUtf8(buf, key, NetworkConfig.MAX_STATE_KEY_LENGTH);
        buf.writeByte(type);
        NetworkCodec.writeStateValue(buf, type, value);
    }

    public static class Handler implements IMessageHandler<PacketStateSync, IMessage> {
        @Override
        public IMessage onMessage(PacketStateSync message, MessageContext ctx) {
            if (ctx.side == Side.CLIENT && message.valid && message.key != null && !message.key.isEmpty()) {
                UINetwork.getClientHandler().handleClientStateSync(message.key, message.value);
            }
            return null;
        }
    }
}
