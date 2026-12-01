package com.x4yi.x4ui.common.network;

import com.x4yi.x4ui.common.X4UIMeta;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public class PacketHandshake implements IMessage {
    private String version;
    private boolean valid = true;

    public PacketHandshake() {}

    public PacketHandshake(String version) {
        this.version = version != null ? version : X4UIMeta.VERSION;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.version = NetworkCodec.readBoundedUtf8(buf, NetworkConfig.MAX_HANDSHAKE_VERSION_LENGTH);
        if (this.version == null) {
            this.valid = false;
            this.version = "";
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkCodec.writeBoundedUtf8(buf, version != null ? version : X4UIMeta.VERSION, NetworkConfig.MAX_HANDSHAKE_VERSION_LENGTH);
    }

    public static class Handler implements IMessageHandler<PacketHandshake, IMessage> {
        @Override
        public IMessage onMessage(PacketHandshake message, MessageContext ctx) {
            if (!message.valid) return null;
            if (ctx.side == Side.CLIENT) {
                UINetwork.getClientHandler().handleClientHandshake(message.version);
                return new PacketHandshake(X4UIMeta.VERSION);
            } else {
                EntityPlayerMP player = ctx.getServerHandler().player;
                if (player != null && player.world != null && !ClientSessionTracker.INSTANCE.hasClient(player)) {
                    if (!UINetwork.allowGlobalPacket(player.getUniqueID())) {
                        return null;
                    }
                    player.getServerWorld().addScheduledTask(() -> {
                        if (!player.hasDisconnected() && !ClientSessionTracker.INSTANCE.hasClient(player)) {
                            ClientSessionTracker.INSTANCE.markClientSupported(player.getUniqueID(), message.version);
                        }
                    });
                }
                return null;
            }
        }
    }
}
