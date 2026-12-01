package com.x4yi.x4ui.common.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class ActionRateLimiter {
    private static final class PlayerBucket {
        private final Object globalLock = new Object();
        private final Object actionLock = new Object();
        double tokens = NetworkConfig.GLOBAL_BURST_CAPACITY;
        long lastRefillNanos = System.nanoTime();
        volatile long lastSeenNanos = System.nanoTime();
        final Map<String, Long> actionLastNanos = new LinkedHashMap<String, Long>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                return size() > NetworkConfig.MAX_TRACKED_ACTIONS_PER_PLAYER;
            }
        };

        boolean tryConsumeGlobal() {
            synchronized (globalLock) {
                long now = System.nanoTime();
                lastSeenNanos = now;
                double elapsedSec = Math.max(0.0, (now - lastRefillNanos) / 1_000_000_000.0);
                lastRefillNanos = now;
                tokens = Math.min(NetworkConfig.GLOBAL_BURST_CAPACITY, tokens + elapsedSec * NetworkConfig.GLOBAL_REFILL_PER_SECOND);
                if (tokens < 1.0) {
                    return false;
                }
                tokens -= 1.0;
                return true;
            }
        }

        boolean tryConsumeAction(String key, long cooldownMs) {
            synchronized (actionLock) {
                long now = System.nanoTime();
                lastSeenNanos = now;
                if (cooldownMs <= 0L) return true;
                long cooldownNanos = cooldownMs * 1_000_000L;
                Long last = actionLastNanos.get(key);
                if (last != null && (now - last) < cooldownNanos) {
                    return false;
                }
                actionLastNanos.put(key, now);
                return true;
            }
        }
    }

    private final Map<UUID, PlayerBucket> buckets = new ConcurrentHashMap<>();
    private volatile long defaultCooldownMs = NetworkConfig.DEFAULT_ACTION_COOLDOWN_MS;

    void setDefaultCooldownMs(long cooldownMs) {
        this.defaultCooldownMs = Math.max(0L, cooldownMs);
    }

    long getDefaultCooldownMs() {
        return defaultCooldownMs;
    }

    private PlayerBucket getOrCreateBucket(UUID playerId) {
        PlayerBucket existing = buckets.get(playerId);
        if (existing != null) return existing;
        if (buckets.size() >= NetworkConfig.MAX_RATE_LIMIT_PLAYERS) {
            sweepIdle(NetworkConfig.RATE_LIMIT_IDLE_EVICT_NANOS);
        }
        return buckets.computeIfAbsent(playerId, id -> new PlayerBucket());
    }

    boolean allowGlobal(UUID playerId) {
        if (playerId == null) return false;
        return getOrCreateBucket(playerId).tryConsumeGlobal();
    }

    boolean allowAction(UUID playerId, String actionKey) {
        if (playerId == null || actionKey == null) return false;
        long cooldown = UINetwork.ACTION_UNSUBSCRIBE_CHANNEL.equals(actionKey)
                ? NetworkConfig.UNSUBSCRIBE_COOLDOWN_MS
                : defaultCooldownMs;
        return getOrCreateBucket(playerId).tryConsumeAction(actionKey, cooldown);
    }

    int sweepIdle(long idleNanos) {
        long now = System.nanoTime();
        int removed = 0;
        for (Map.Entry<UUID, PlayerBucket> entry : buckets.entrySet()) {
            PlayerBucket bucket = entry.getValue();
            if (now - bucket.lastSeenNanos >= idleNanos) {
                if (buckets.remove(entry.getKey(), bucket)) {
                    removed++;
                }
            }
        }
        return removed;
    }

    int trackedPlayerCount() {
        return buckets.size();
    }

    void clearPlayer(UUID playerId) {
        if (playerId != null) {
            buckets.remove(playerId);
        }
    }

    void clearAll() {
        buckets.clear();
    }
}
