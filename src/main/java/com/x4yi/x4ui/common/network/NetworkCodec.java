package com.x4yi.x4ui.common.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class NetworkCodec {
    private NetworkCodec() {}

    public static void writeBoundedUtf8(ByteBuf buf, @Nullable String value, int maxChars) {
        String s = value != null ? value : "";
        if (s.length() > maxChars) {
            s = s.substring(0, maxChars);
        }
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        ByteBufUtils.writeVarInt(buf, bytes.length, 3);
        buf.writeBytes(bytes);
    }

    public static String readBoundedUtf8(ByteBuf buf, int maxChars) {
        if (buf == null || !buf.isReadable()) return null;
        int byteLen = readVarIntSafe(buf, 3);
        int maxBytes = Math.max(1, maxChars) * 4;
        if (byteLen < 0 || byteLen > maxBytes || byteLen > buf.readableBytes()) {
            return null;
        }
        byte[] bytes = new byte[byteLen];
        buf.readBytes(bytes);
        String s = new String(bytes, StandardCharsets.UTF_8);
        return s.length() > maxChars ? s.substring(0, maxChars) : s;
    }

    public static int readVarIntSafe(ByteBuf buf, int maxBytes) {
        int result = 0;
        int shift = 0;
        for (int i = 0; i < maxBytes; i++) {
            if (!buf.isReadable()) return -1;
            byte b = buf.readByte();
            result |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
            shift += 7;
        }
        return -1;
    }

    public static void writeOptionalTag(ByteBuf buf, @Nullable NBTTagCompound tag) {
        if (tag != null) {
            buf.writeBoolean(true);
            ByteBufUtils.writeTag(buf, tag);
        } else {
            buf.writeBoolean(false);
        }
    }

    public static NBTTagCompound readBoundedTag(ByteBuf buf, int maxBytes) throws IOException {
        if (buf == null || !buf.isReadable()) return null;
        int idx = buf.readerIndex();
        byte marker = buf.readByte();
        if (marker == 0) {
            return null;
        }
        buf.readerIndex(idx);
        try (ByteBufInputStream in = new ByteBufInputStream(buf)) {
            return CompressedStreamTools.read(in, new NBTSizeTracker(maxBytes));
        }
    }

    public static byte resolveStateType(Object value) {
        if (value instanceof Integer) return PacketStateSync.TYPE_INT;
        if (value instanceof Long) return PacketStateSync.TYPE_LONG;
        if (value instanceof Float) return PacketStateSync.TYPE_FLOAT;
        if (value instanceof Double) return PacketStateSync.TYPE_DOUBLE;
        if (value instanceof Boolean) return PacketStateSync.TYPE_BOOLEAN;
        if (value instanceof NBTTagCompound) return PacketStateSync.TYPE_NBT;
        return PacketStateSync.TYPE_STRING;
    }

    public static Object copyStateValue(Object value) {
        if (value instanceof NBTTagCompound) {
            return ((NBTTagCompound) value).copy();
        }
        return value;
    }

    public static Object readStateValue(ByteBuf buf, byte type, int maxNbtBytes) throws IOException {
        switch (type) {
            case PacketStateSync.TYPE_INT:
                if (buf.readableBytes() < 4) return null;
                return buf.readInt();
            case PacketStateSync.TYPE_LONG:
                if (buf.readableBytes() < 8) return null;
                return buf.readLong();
            case PacketStateSync.TYPE_FLOAT:
                if (buf.readableBytes() < 4) return null;
                return buf.readFloat();
            case PacketStateSync.TYPE_DOUBLE:
                if (buf.readableBytes() < 8) return null;
                return buf.readDouble();
            case PacketStateSync.TYPE_BOOLEAN:
                if (buf.readableBytes() < 1) return null;
                return buf.readBoolean();
            case PacketStateSync.TYPE_NBT:
                return readBoundedTag(buf, maxNbtBytes);
            case PacketStateSync.TYPE_STRING:
            default:
                return readBoundedUtf8(buf, NetworkConfig.MAX_STATE_STRING_LENGTH);
        }
    }

    public static void writeStateValue(ByteBuf buf, byte type, Object value) {
        switch (type) {
            case PacketStateSync.TYPE_INT: buf.writeInt((Integer) value); break;
            case PacketStateSync.TYPE_LONG: buf.writeLong((Long) value); break;
            case PacketStateSync.TYPE_FLOAT: buf.writeFloat((Float) value); break;
            case PacketStateSync.TYPE_DOUBLE: buf.writeDouble((Double) value); break;
            case PacketStateSync.TYPE_BOOLEAN: buf.writeBoolean((Boolean) value); break;
            case PacketStateSync.TYPE_NBT: ByteBufUtils.writeTag(buf, (NBTTagCompound) value); break;
            case PacketStateSync.TYPE_STRING:
            default:
                writeBoundedUtf8(buf, value != null ? value.toString() : "", NetworkConfig.MAX_STATE_STRING_LENGTH);
                break;
        }
    }
}
