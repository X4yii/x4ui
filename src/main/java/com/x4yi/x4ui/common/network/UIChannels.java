package com.x4yi.x4ui.common.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerList;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UIChannels {
    private static final Object SUBSCRIPTION_LOCK = new Object();
    private static final Map<String, Set<UUID>> CHANNELS = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<String>> PLAYER_CHANNELS = new ConcurrentHashMap<>();

    private UIChannels() {}

    public static void subscribe(EntityPlayerMP player, String channelId) {
        if (player == null || channelId == null || channelId.isEmpty()) {
            return;
        }
        subscribe(player.getUniqueID(), channelId);
    }

    static void subscribe(UUID playerId, String channelId) {
        if (playerId == null || channelId == null || channelId.isEmpty()) {
            return;
        }
        synchronized (SUBSCRIPTION_LOCK) {
            CHANNELS.computeIfAbsent(channelId, k -> ConcurrentHashMap.newKeySet()).add(playerId);
            PLAYER_CHANNELS.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(channelId);
        }
    }

    public static void unsubscribe(EntityPlayerMP player, String channelId) {
        if (player == null || channelId == null || channelId.isEmpty()) {
            return;
        }
        unsubscribe(player.getUniqueID(), channelId);
    }

    public static void unsubscribe(UUID playerId, String channelId) {
        if (playerId == null || channelId == null || channelId.isEmpty()) {
            return;
        }
        synchronized (SUBSCRIPTION_LOCK) {
            Set<UUID> subs = CHANNELS.get(channelId);
            if (subs != null) {
                subs.remove(playerId);
                if (subs.isEmpty()) CHANNELS.remove(channelId);
            }
            Set<String> chs = PLAYER_CHANNELS.get(playerId);
            if (chs != null) {
                chs.remove(channelId);
                if (chs.isEmpty()) PLAYER_CHANNELS.remove(playerId);
            }
        }
    }

    public static void unsubscribeAll(EntityPlayerMP player) {
        if (player != null) {
            unsubscribeAll(player.getUniqueID());
        }
    }

    public static void unsubscribeAll(UUID playerId) {
        if (playerId == null) return;
        synchronized (SUBSCRIPTION_LOCK) {
            Set<String> chs = PLAYER_CHANNELS.remove(playerId);
            if (chs == null || chs.isEmpty()) return;
            for (String channelId : chs) {
                Set<UUID> subs = CHANNELS.get(channelId);
                if (subs != null) {
                    subs.remove(playerId);
                    if (subs.isEmpty()) CHANNELS.remove(channelId);
                }
            }
        }
    }

    static Set<UUID> snapshotSubscriberIds(String channelId) {
        if (channelId == null) return Collections.emptySet();
        synchronized (SUBSCRIPTION_LOCK) {
            Set<UUID> ids = CHANNELS.get(channelId);
            if (ids == null || ids.isEmpty()) return Collections.emptySet();
            return new HashSet<>(ids);
        }
    }

    private static PlayerList getPlayerList() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        return server != null ? server.getPlayerList() : null;
    }

    public static Set<EntityPlayerMP> getSubscribers(String channelId) {
        Set<UUID> ids = snapshotSubscriberIds(channelId);
        if (ids.isEmpty()) return Collections.emptySet();
        PlayerList playerList = getPlayerList();
        if (playerList == null) return Collections.emptySet();
        Set<EntityPlayerMP> result = new HashSet<>();
        for (UUID id : ids) {
            EntityPlayerMP mp = playerList.getPlayerByUUID(id);
            if (mp != null) {
                result.add(mp);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static void broadcastState(String channelId, String key, Object value) {
        if (key == null || key.isEmpty()) return;
        Set<UUID> ids = snapshotSubscriberIds(channelId);
        if (ids.isEmpty()) return;
        PlayerList playerList = getPlayerList();
        if (playerList == null) return;
        PacketStateSync packet = new PacketStateSync(key, value);
        for (UUID id : ids) {
            EntityPlayerMP player = playerList.getPlayerByUUID(id);
            if (player != null && UINetwork.hasClient(player)) {
                UINetwork.CHANNEL.sendTo(packet, player);
            }
        }
    }

    public static void broadcastBatch(String channelId, Map<String, Object> entries) {
        if (entries == null || entries.isEmpty()) return;
        Set<UUID> ids = snapshotSubscriberIds(channelId);
        if (ids.isEmpty()) return;
        PlayerList playerList = getPlayerList();
        if (playerList == null) return;
        List<PacketStateBatch> packets = buildBatchPackets(entries);
        for (UUID id : ids) {
            EntityPlayerMP player = playerList.getPlayerByUUID(id);
            if (player != null && UINetwork.hasClient(player)) {
                for (int i = 0; i < packets.size(); i++) {
                    UINetwork.CHANNEL.sendTo(packets.get(i), player);
                }
            }
        }
    }

    private static List<PacketStateBatch> buildBatchPackets(Map<String, Object> entries) {
        List<PacketStateBatch> packets = new ArrayList<>();
        if (entries.size() <= NetworkConfig.MAX_BATCH_ENTRIES) {
            packets.add(new PacketStateBatch(entries));
            return packets;
        }
        Map<String, Object> chunk = new LinkedHashMap<>(NetworkConfig.MAX_BATCH_ENTRIES);
        for (Map.Entry<String, Object> entry : entries.entrySet()) {
            chunk.put(entry.getKey(), entry.getValue());
            if (chunk.size() >= NetworkConfig.MAX_BATCH_ENTRIES) {
                packets.add(new PacketStateBatch(chunk));
                chunk = new LinkedHashMap<>(NetworkConfig.MAX_BATCH_ENTRIES);
            }
        }
        if (!chunk.isEmpty()) {
            packets.add(new PacketStateBatch(chunk));
        }
        return packets;
    }

    public static void broadcastToast(String channelId, String title, String message, float durationSeconds) {
        Set<UUID> ids = snapshotSubscriberIds(channelId);
        if (ids.isEmpty()) return;
        PlayerList playerList = getPlayerList();
        if (playerList == null) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("title", title != null ? title : "");
        tag.setString("message", message != null ? message : "");
        tag.setFloat("duration", durationSeconds);
        PacketServerCommand packet = new PacketServerCommand(PacketServerCommand.CMD_SHOW_TOAST, "toast", tag);
        for (UUID id : ids) {
            EntityPlayerMP player = playerList.getPlayerByUUID(id);
            if (player != null && UINetwork.hasClient(player)) {
                UINetwork.CHANNEL.sendTo(packet, player);
            }
        }
    }

    public static void closeChannelScreens(String channelId) {
        if (channelId == null) return;
        Set<UUID> ids;
        synchronized (SUBSCRIPTION_LOCK) {
            ids = CHANNELS.remove(channelId);
            if (ids == null || ids.isEmpty()) return;
            for (UUID id : ids) {
                Set<String> chs = PLAYER_CHANNELS.get(id);
                if (chs != null) {
                    chs.remove(channelId);
                    if (chs.isEmpty()) PLAYER_CHANNELS.remove(id);
                }
            }
        }
        PlayerList playerList = getPlayerList();
        if (playerList == null) return;
        PacketServerCommand packet = new PacketServerCommand(PacketServerCommand.CMD_CLOSE_SCREEN, "", null);
        for (UUID id : ids) {
            EntityPlayerMP player = playerList.getPlayerByUUID(id);
            if (player != null && UINetwork.hasClient(player)) {
                UINetwork.CHANNEL.sendTo(packet, player);
            }
        }
    }

    static void clearAll() {
        synchronized (SUBSCRIPTION_LOCK) {
            CHANNELS.clear();
            PLAYER_CHANNELS.clear();
        }
    }
}
