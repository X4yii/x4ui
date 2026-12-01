package com.x4yi.x4ui.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.io.IOException;

public class PacketServerCommand implements IMessage {
    public static final byte CMD_OPEN_SCREEN = 0;
    public static final byte CMD_CLOSE_SCREEN = 1;
    public static final byte CMD_SHOW_TOAST = 2;

    private byte command;
    private String targetId;
    private NBTTagCompound payload;
    private boolean valid = true;

    public PacketServerCommand() {}

    public PacketServerCommand(byte command, String targetId, NBTTagCompound payload) {
        this.command = command;
        this.targetId = targetId != null ? targetId : "";
        this.payload = payload != null ? payload.copy() : null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        if (!buf.isReadable()) {
            this.valid = false;
            return;
        }
        this.command = buf.readByte();
        this.targetId = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_COMMAND_TYPE_LENGTH);
        if (this.targetId == null || !buf.isReadable()) {
            this.valid = false;
            return;
        }
        if (buf.readBoolean()) {
            try {
                this.payload = NetworkCodec.readBoundedTag(buf, NetworkConfig.MAX_S2C_NBT_BYTES);
            } catch (IOException | RuntimeException e) {
                this.valid = false;
                this.payload = null;
            }
        } else {
            this.payload = null;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(command);
        NetworkCodec.writeBoundedUtf8(buf, targetId, NetworkConfig.MAX_COMMAND_TYPE_LENGTH);
        NetworkCodec.writeOptionalTag(buf, payload);
    }

    public static class Handler implements IMessageHandler<PacketServerCommand, IMessage> {
        @Override
        public IMessage onMessage(PacketServerCommand message, MessageContext ctx) {
            if (ctx.side == Side.CLIENT && message.valid) {
                UINetwork.getClientHandler().handleClientCommand(message.command, message.targetId, message.payload);
            }
            return null;
        }
    }
}
