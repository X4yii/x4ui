package com.x4yi.x4ui.common.network;

import com.x4yi.x4ui.common.X4UIMeta;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class UINetwork {
    static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(X4UIMeta.MODID);
    public static final String INTERNAL_CHANNEL_KEY = "__x4ui_channel";
    public static final String ACTION_UNSUBSCRIBE_CHANNEL = "__x4ui:unsubscribe_channel";

    private static final class ActionEntry {
        final IServerActionHandler handler;
        final ActionGuard guard;

        ActionEntry(IServerActionHandler handler, @Nullable ActionGuard guard) {
            this.handler = handler;
            this.guard = guard;
        }
    }

    private static final class RpcEntry {
        final IServerRpcHandler handler;
        final ActionGuard guard;

        RpcEntry(IServerRpcHandler handler, @Nullable ActionGuard guard) {
            this.handler = handler;
            this.guard = guard;
        }
    }

    private static final Map<String, ActionEntry> ACTION_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<String, RpcEntry> RPC_HANDLERS = new ConcurrentHashMap<>();
    private static final ActionRateLimiter RATE_LIMITER = new ActionRateLimiter();
    private static final RpcClientTracker RPC_TRACKER = new RpcClientTracker();

    private static volatile boolean initialized = false;
    private static volatile boolean serverSupported = false;
    private static volatile String remoteServerVersion = null;
    private static volatile NetworkClientHandler clientHandler = NetworkClientHandler.NOOP;

    private UINetwork() {}

    public static void setClientHandler(@Nullable NetworkClientHandler handler) {
        clientHandler = handler != null ? handler : NetworkClientHandler.NOOP;
    }

    static NetworkClientHandler getClientHandler() {
        return clientHandler;
    }

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        int id = 0;
        CHANNEL.registerMessage(PacketHandshake.Handler.class, PacketHandshake.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketHandshake.Handler.class, PacketHandshake.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketGuiAction.Handler.class, PacketGuiAction.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketStateSync.Handler.class, PacketStateSync.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketServerCommand.Handler.class, PacketServerCommand.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketStateBatch.Handler.class, PacketStateBatch.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketGuiRpc.Handler.class, PacketGuiRpc.class, id++, Side.SERVER);
        CHANNEL.registerMessage(PacketGuiRpc.Handler.class, PacketGuiRpc.class, id++, Side.CLIENT);

        registerActionHandler(ACTION_UNSUBSCRIBE_CHANNEL, (player, actionId, data) -> {
            if (data != null && data.hasKey(INTERNAL_CHANNEL_KEY)) {
                UIChannels.unsubscribe(player, data.getString(INTERNAL_CHANNEL_KEY));
            }
        });
    }

    static void setServerSupported(boolean supported, @Nullable String version) {
        serverSupported = supported;
        remoteServerVersion = supported ? version : null;
        if (!supported) {
            RPC_TRACKER.cancelAll();
        }
    }

    public static void onClientHandshakeAccepted(@Nullable String version) {
        setServerSupported(true, version);
    }

    public static void onClientDisconnected() {
        setServerSupported(false, null);
    }

    public static void onServerStopped() {
        UIChannels.clearAll();
        ClientSessionTracker.clearAll();
        RATE_LIMITER.clearAll();
    }

    public static boolean isServerSupported() {
        return serverSupported;
    }

    public static String getRemoteServerVersion() {
        return remoteServerVersion;
    }

    public static boolean hasClient(EntityPlayerMP player) {
        return ClientSessionTracker.INSTANCE.hasClient(player);
    }

    public static void setDefaultRateLimitMs(long cooldownMs) {
        RATE_LIMITER.setDefaultCooldownMs(cooldownMs);
    }

    public static long getDefaultRateLimitMs() {
        return RATE_LIMITER.getDefaultCooldownMs();
    }

    public static void registerActionHandler(String actionId, IServerActionHandler handler) {
        registerActionHandler(actionId, null, handler);
    }

    public static void registerActionHandler(String actionId, @Nullable ActionGuard guard, IServerActionHandler handler) {
        if (actionId != null && !actionId.isEmpty() && handler != null) {
            ACTION_HANDLERS.put(actionId, new ActionEntry(handler, guard));
        }
    }

    public static IServerActionHandler getActionHandler(String actionId) {
        ActionEntry entry = actionId != null ? ACTION_HANDLERS.get(actionId) : null;
        return entry != null ? entry.handler : null;
    }

    public static void onRpc(String rpcId, IServerRpcHandler handler) {
        onRpc(rpcId, null, handler);
    }

    public static void onRpc(String rpcId, @Nullable ActionGuard guard, IServerRpcHandler handler) {
        if (rpcId != null && !rpcId.isEmpty() && handler != null) {
            RPC_HANDLERS.put(rpcId, new RpcEntry(handler, guard));
        }
    }

    public static void unregisterActionHandler(String actionId) {
        if (actionId != null) {
            ACTION_HANDLERS.remove(actionId);
        }
    }

    public static void unregisterRpc(String rpcId) {
        if (rpcId != null) {
            RPC_HANDLERS.remove(rpcId);
        }
    }

    static boolean allowGlobalPacket(UUID playerId) {
        return RATE_LIMITER.allowGlobal(playerId);
    }

    static void clearRateLimits(UUID playerId) {
        RATE_LIMITER.clearPlayer(playerId);
    }

    static void dispatchActionOnServer(EntityPlayerMP player, String actionId, @Nullable NBTTagCompound data) {
        if (player == null || actionId == null || actionId.isEmpty()) return;
        ActionEntry entry = ACTION_HANDLERS.get(actionId);
        boolean containerHandles = player.openContainer instanceof IServerActionHandler;
        if (entry == null && !containerHandles) {
            RATE_LIMITER.allowAction(player.getUniqueID(), "__unknown__");
            return;
        }
        String rateKey = entry != null ? actionId : "__container__";
        if (!RATE_LIMITER.allowAction(player.getUniqueID(), rateKey)) {
            return;
        }
        if (entry != null) {
            if (entry.guard != null && !entry.guard.allow(player, data)) {
                return;
            }
            entry.handler.onAction(player, actionId, data);
            return;
        }
        if (containerHandles && player.openContainer.canInteractWith(player)) {
            ((IServerActionHandler) player.openContainer).onAction(player, actionId, data);
        }
    }

    static RpcResult dispatchRpcOnServer(EntityPlayerMP player, String rpcId, @Nullable NBTTagCompound params) {
        if (player == null || rpcId == null || rpcId.isEmpty()) {
            return RpcResult.error(NetworkConfig.ERR_UNKNOWN_RPC, "Missing player or rpcId");
        }
        RpcEntry entry = RPC_HANDLERS.get(rpcId);
        if (entry == null) {
            if (!RATE_LIMITER.allowAction(player.getUniqueID(), "__unknown_rpc__")) {
                return RpcResult.error(NetworkConfig.ERR_RATE_LIMITED, "Too many requests");
            }
            return RpcResult.error(NetworkConfig.ERR_UNKNOWN_RPC, "No RPC handler registered for: " + rpcId);
        }
        if (!RATE_LIMITER.allowAction(player.getUniqueID(), rpcId)) {
            return RpcResult.error(NetworkConfig.ERR_RATE_LIMITED, "Too many requests");
        }
        if (entry.guard != null && !entry.guard.allow(player, params)) {
            return RpcResult.error(NetworkConfig.ERR_FORBIDDEN, "ActionGuard rejected request");
        }
        try {
            RpcResult result = entry.handler.handle(player, params != null ? params : new NBTTagCompound());
            return result != null ? result : RpcResult.ok();
        } catch (Exception e) {
            if (X4UIMeta.getLogger() != null) {
                X4UIMeta.getLogger().error("RPC '{}' failed on server", rpcId, e);
            }
            return RpcResult.error(NetworkConfig.ERR_INTERNAL, "Internal server error");
        }
    }

    public static void sendActionToServer(String actionId, @Nullable NBTTagCompound data) {
        if (!serverSupported || actionId == null || actionId.isEmpty()) {
            return;
        }
        CHANNEL.sendToServer(new PacketGuiAction(actionId, data));
    }

    public static void sendActionOrLocal(String actionId, @Nullable NBTTagCompound data, @Nullable Runnable localFallback) {
        if (serverSupported) {
            sendActionToServer(actionId, data);
        } else if (localFallback != null) {
            localFallback.run();
        }
    }

    public static long request(String rpcId, @Nullable NBTTagCompound params, Consumer<RpcResult> callback) {
        return request(rpcId, params, NetworkConfig.DEFAULT_RPC_TIMEOUT_MS, callback);
    }

    public static long request(String rpcId, @Nullable NBTTagCompound params, long timeoutMs, Consumer<RpcResult> callback) {
        if (callback == null || rpcId == null || rpcId.isEmpty()) {
            return -1L;
        }
        if (!serverSupported) {
            callback.accept(RpcResult.error(NetworkConfig.ERR_NO_SERVER_SUPPORT, "Server does not have x4ui installed"));
            return -1L;
        }
        long id = RPC_TRACKER.register(timeoutMs, callback);
        if (id > 0L) {
            CHANNEL.sendToServer(PacketGuiRpc.request(id, rpcId, params));
        }
        return id;
    }

    public static void cancelPendingRpc(long requestId) {
        RPC_TRACKER.cancel(requestId);
    }

    public static void sweepExpiredRpcs() {
        RPC_TRACKER.sweepExpired();
    }

    public static void deliverRpcResult(long requestId, RpcResult result) {
        RPC_TRACKER.deliver(requestId, result);
    }

    public static void syncState(EntityPlayerMP player, String key, Object value) {
        if (player != null && key != null && !key.isEmpty()) {
            CHANNEL.sendTo(new PacketStateSync(key, value), player);
        }
    }

    public static void syncBatch(EntityPlayerMP player, Map<String, Object> entries) {
        if (player == null || entries == null || entries.isEmpty()) return;
        if (entries.size() <= NetworkConfig.MAX_BATCH_ENTRIES) {
            CHANNEL.sendTo(new PacketStateBatch(entries), player);
            return;
        }
        Map<String, Object> chunk = new LinkedHashMap<>(NetworkConfig.MAX_BATCH_ENTRIES);
        for (Map.Entry<String, Object> entry : entries.entrySet()) {
            chunk.put(entry.getKey(), entry.getValue());
            if (chunk.size() >= NetworkConfig.MAX_BATCH_ENTRIES) {
                CHANNEL.sendTo(new PacketStateBatch(chunk), player);
                chunk = new LinkedHashMap<>(NetworkConfig.MAX_BATCH_ENTRIES);
            }
        }
        if (!chunk.isEmpty()) {
            CHANNEL.sendTo(new PacketStateBatch(chunk), player);
        }
    }

    public static void openScreen(EntityPlayerMP player, String screenId, @Nullable NBTTagCompound data) {
        if (player != null && screenId != null && !screenId.isEmpty()) {
            CHANNEL.sendTo(new PacketServerCommand(PacketServerCommand.CMD_OPEN_SCREEN, screenId, data), player);
        }
    }

    public static void openChannelScreen(EntityPlayerMP player, String screenId, String channelId, @Nullable NBTTagCompound data) {
        if (player == null || screenId == null || screenId.isEmpty()) return;
        NBTTagCompound payload = data != null ? data.copy() : new NBTTagCompound();
        if (channelId != null && !channelId.isEmpty()) {
            UIChannels.subscribe(player, channelId);
            payload.setString(INTERNAL_CHANNEL_KEY, channelId);
        }
        openScreen(player, screenId, payload);
    }

    public static void closeScreen(EntityPlayerMP player) {
        if (player != null) {
            CHANNEL.sendTo(new PacketServerCommand(PacketServerCommand.CMD_CLOSE_SCREEN, "", null), player);
        }
    }

    public static void sendToast(EntityPlayerMP player, String title, String message, float durationSeconds) {
        if (player == null) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("title", title != null ? title : "");
        tag.setString("message", message != null ? message : "");
        tag.setFloat("duration", durationSeconds);
        CHANNEL.sendTo(new PacketServerCommand(PacketServerCommand.CMD_SHOW_TOAST, "toast", tag), player);
    }
}
