package com.x4yi.x4ui.common.network;

import com.x4yi.x4ui.common.X4UIMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

final class RpcClientTracker {
    private static final class PendingRpc {
        final Consumer<RpcResult> callback;
        final long expiresAtNanos;

        PendingRpc(Consumer<RpcResult> callback, long expiresAtNanos) {
            this.callback = callback;
            this.expiresAtNanos = expiresAtNanos;
        }
    }

    private final Map<Long, PendingRpc> pending = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1L);

    long register(long timeoutMs, Consumer<RpcResult> callback) {
        if (pending.size() >= NetworkConfig.MAX_PENDING_RPCS) {
            invokeSafely(callback, RpcResult.error(NetworkConfig.ERR_OVERFLOW, "Too many pending RPC requests"));
            return -1L;
        }
        long clampedMs = Math.max(NetworkConfig.MIN_RPC_TIMEOUT_MS, Math.min(NetworkConfig.MAX_RPC_TIMEOUT_MS, timeoutMs));
        long id = nextId.getAndIncrement();
        long expires = System.nanoTime() + clampedMs * 1_000_000L;
        pending.put(id, new PendingRpc(callback, expires));
        return id;
    }

    void cancel(long requestId) {
        if (requestId > 0L) {
            pending.remove(requestId);
        }
    }

    void cancelAll() {
        if (pending.isEmpty()) return;
        List<PendingRpc> cancelled = new ArrayList<>();
        for (Map.Entry<Long, PendingRpc> entry : pending.entrySet()) {
            if (pending.remove(entry.getKey(), entry.getValue())) {
                cancelled.add(entry.getValue());
            }
        }
        if (cancelled.isEmpty()) return;
        RpcResult err = RpcResult.error(NetworkConfig.ERR_CANCELLED, "Disconnected from server");
        for (PendingRpc item : cancelled) {
            invokeSafely(item.callback, err);
        }
    }

    void sweepExpired() {
        if (pending.isEmpty()) return;
        long now = System.nanoTime();
        List<PendingRpc> expired = null;
        for (Map.Entry<Long, PendingRpc> entry : pending.entrySet()) {
            PendingRpc item = entry.getValue();
            if (now - item.expiresAtNanos >= 0L && pending.remove(entry.getKey(), item)) {
                if (expired == null) {
                    expired = new ArrayList<>();
                }
                expired.add(item);
            }
        }
        if (expired != null) {
            RpcResult timeoutErr = RpcResult.error(NetworkConfig.ERR_TIMEOUT, "RPC request timed out");
            for (PendingRpc item : expired) {
                invokeSafely(item.callback, timeoutErr);
            }
        }
    }

    void deliver(long requestId, RpcResult result) {
        PendingRpc item = pending.remove(requestId);
        if (item != null) {
            invokeSafely(item.callback, result);
        }
    }

    private static void invokeSafely(Consumer<RpcResult> callback, RpcResult result) {
        if (callback == null) return;
        try {
            callback.accept(result);
        } catch (Exception e) {
            if (X4UIMeta.getLogger() != null) {
                X4UIMeta.getLogger().warn("RPC callback threw exception", e);
            }
        }
    }
}
