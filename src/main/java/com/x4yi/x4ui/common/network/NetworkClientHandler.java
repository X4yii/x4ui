package com.x4yi.x4ui.common.network;

import net.minecraft.nbt.NBTTagCompound;

import java.util.Map;

public interface NetworkClientHandler {
    NetworkClientHandler NOOP = new NetworkClientHandler() {};

    default void handleClientHandshake(String serverVersion) {
    }

    default void handleClientStateSync(String key, Object value) {
    }

    default void handleClientStateBatch(Map<String, Object> entries) {
    }

    default void handleClientCommand(byte command, String targetId, NBTTagCompound payload) {
    }

    default void handleClientRpcResponse(long requestId, RpcResult result) {
    }
}
