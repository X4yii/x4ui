package com.x4yi.x4ui.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class PacketStateBatch implements IMessage {
    private Map<String, Object> entries;
    private boolean valid = true;

    public PacketStateBatch() {
        this.entries = Collections.emptyMap();
    }

    public PacketStateBatch(Map<String, Object> entries) {
        if (entries == null || entries.isEmpty()) {
            this.entries = Collections.emptyMap();
        } else {
            Map<String, Object> copy = new LinkedHashMap<>(Math.min(entries.size(), NetworkConfig.MAX_BATCH_ENTRIES));
            int count = 0;
            for (Map.Entry<String, Object> e : entries.entrySet()) {
                if (count >= NetworkConfig.MAX_BATCH_ENTRIES) break;
                if (e.getKey() != null) {
                    copy.put(e.getKey(), NetworkCodec.copyStateValue(e.getValue()));
                    count++;
                }
            }
            this.entries = copy;
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        if (buf.readableBytes() < 4) {
            this.valid = false;
            return;
        }
        int rawCount = buf.readInt();
        if (rawCount < 0 || rawCount > NetworkConfig.MAX_BATCH_ENTRIES) {
            this.valid = false;
            return;
        }
        Map<String, Object> map = new LinkedHashMap<>(rawCount);
        try {
            for (int i = 0; i < rawCount; i++) {
                String key = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_STATE_KEY_LENGTH);
                if (key == null || !buf.isReadable()) {
                    this.valid = false;
                    return;
                }
                byte type = buf.readByte();
                Object val = NetworkCodec.readStateValue(buf, type, NetworkConfig.MAX_S2C_NBT_BYTES);
                if (val == null && type != PacketStateSync.TYPE_NBT) {
                    this.valid = false;
                    return;
                }
                if (!key.isEmpty()) {
                    map.put(key, val);
                }
            }
            this.entries = map;
        } catch (IOException | RuntimeException e) {
            this.valid = false;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int count = Math.min(entries.size(), NetworkConfig.MAX_BATCH_ENTRIES);
        buf.writeInt(count);
        int written = 0;
        for (Map.Entry<String, Object> entry : entries.entrySet()) {
            if (written >= count) break;
            String key = entry.getKey() != null ? entry.getKey() : "";
            Object val = entry.getValue();
            byte type = NetworkCodec.resolveStateType(val);
            NetworkCodec.writeBoundedUtf8(buf, key, NetworkConfig.MAX_STATE_KEY_LENGTH);
            buf.writeByte(type);
            NetworkCodec.writeStateValue(buf, type, val);
            written++;
        }
    }

    public static class Handler implements IMessageHandler<PacketStateBatch, IMessage> {
        @Override
        public IMessage onMessage(PacketStateBatch message, MessageContext ctx) {
            if (ctx.side == Side.CLIENT && message.valid && message.entries != null && !message.entries.isEmpty()) {
                UINetwork.getClientHandler().handleClientStateBatch(message.entries);
            }
            return null;
        }
    }
}
