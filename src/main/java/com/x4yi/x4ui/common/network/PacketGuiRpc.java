package com.x4yi.x4ui.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.io.IOException;

public class PacketGuiRpc implements IMessage {
    private boolean isResponse;
    private long requestId;
    private String rpcId;
    private boolean ok;
    private String errorCode;
    private String errorMessage;
    private NBTTagCompound payload;
    private boolean valid = true;

    public PacketGuiRpc() {}

    public static PacketGuiRpc request(long requestId, String rpcId, @Nullable NBTTagCompound params) {
        PacketGuiRpc msg = new PacketGuiRpc();
        msg.isResponse = false;
        msg.requestId = requestId;
        msg.rpcId = rpcId != null ? rpcId : "";
        msg.payload = params != null ? params.copy() : null;
        return msg;
    }

    public static PacketGuiRpc response(long requestId, RpcResult result) {
        PacketGuiRpc msg = new PacketGuiRpc();
        msg.isResponse = true;
        msg.requestId = requestId;
        msg.ok = result != null && result.isOk();
        msg.errorCode = result != null ? result.getErrorCode() : NetworkConfig.ERR_INTERNAL;
        msg.errorMessage = result != null ? result.getErrorMessage() : "Null RPC result";
        msg.payload = result != null ? result.getData() : null;
        return msg;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        if (buf.readableBytes() < 9) {
            this.valid = false;
            return;
        }
        this.isResponse = buf.readBoolean();
        this.requestId = buf.readLong();
        try {
            if (!this.isResponse) {
                this.rpcId = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_RPC_ID_LENGTH);
                if (this.rpcId == null || !buf.isReadable()) {
                    this.valid = false;
                    return;
                }
                this.payload = buf.readBoolean()
                        ? NetworkCodec.readBoundedTag(buf, NetworkConfig.MAX_C2S_NBT_BYTES)
                        : null;
            } else {
                if (!buf.isReadable()) {
                    this.valid = false;
                    return;
                }
                this.ok = buf.readBoolean();
                this.errorCode = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_RPC_ERROR_CODE_LENGTH);
                this.errorMessage = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_RPC_ERROR_MESSAGE_LENGTH);
                if (this.errorCode == null || this.errorMessage == null || !buf.isReadable()) {
                    this.valid = false;
                    return;
                }
                this.payload = buf.readBoolean()
                        ? NetworkCodec.readBoundedTag(buf, NetworkConfig.MAX_S2C_NBT_BYTES)
                        : null;
            }
        } catch (IOException | RuntimeException e) {
            this.valid = false;
            this.payload = null;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(isResponse);
        buf.writeLong(requestId);
        if (!isResponse) {
            NetworkCodec.writeBoundedUtf8(buf, rpcId, NetworkConfig.MAX_RPC_ID_LENGTH);
            NetworkCodec.writeOptionalTag(buf, payload);
        } else {
            buf.writeBoolean(ok);
            NetworkCodec.writeBoundedUtf8(buf, errorCode, NetworkConfig.MAX_RPC_ERROR_CODE_LENGTH);
            NetworkCodec.writeBoundedUtf8(buf, errorMessage, NetworkConfig.MAX_RPC_ERROR_MESSAGE_LENGTH);
            NetworkCodec.writeOptionalTag(buf, payload);
        }
    }

    public static class Handler implements IMessageHandler<PacketGuiRpc, IMessage> {
        @Override
        public IMessage onMessage(PacketGuiRpc message, MessageContext ctx) {
            if (!message.valid) return null;
            if (ctx.side == Side.SERVER && !message.isResponse) {
                final EntityPlayerMP player = ctx.getServerHandler().player;
                if (player == null || player.world == null || message.rpcId == null || message.rpcId.isEmpty()) {
                    return null;
                }
                if (!UINetwork.allowGlobalPacket(player.getUniqueID())) {
                    return null;
                }
                final NBTTagCompound safePayload = message.payload != null ? message.payload.copy() : null;
                player.getServerWorld().addScheduledTask(() -> {
                    if (player.hasDisconnected()) return;
                    RpcResult res = UINetwork.dispatchRpcOnServer(player, message.rpcId, safePayload);
                    UINetwork.CHANNEL.sendTo(PacketGuiRpc.response(message.requestId, res), player);
                });
            } else if (ctx.side == Side.CLIENT && message.isResponse) {
                RpcResult res = message.ok
                        ? RpcResult.ok(message.payload)
                        : RpcResult.error(message.errorCode, message.errorMessage);
                UINetwork.getClientHandler().handleClientRpcResponse(message.requestId, res);
            }
            return null;
        }
    }
}
