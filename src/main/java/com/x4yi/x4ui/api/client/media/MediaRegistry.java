package com.x4yi.x4ui.api.client.media;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MediaRegistry {
    private static final Set<String> requiredFFmpegMods = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<String, Set<String>> registeredMediaByMod = new ConcurrentHashMap<>();
    private static volatile Runnable mediaEngineActivator;

    public static void setMediaEngineActivator(Runnable activator) {
        mediaEngineActivator = activator;
        if (activator != null && !requiredFFmpegMods.isEmpty()) {
            activator.run();
        }
    }

    public static void requireFFmpeg(String modId) {
        if (modId != null && !modId.trim().isEmpty()) {
            requiredFFmpegMods.add(modId.toLowerCase(Locale.ROOT));
            Runnable activator = mediaEngineActivator;
            if (activator != null) {
                activator.run();
            }
        }
    }

    public static void registerMedia(String modId, Collection<String> urls) {
        if (modId == null || urls == null || urls.isEmpty()) return;
        String cleanModId = modId.toLowerCase(Locale.ROOT);
        requireFFmpeg(cleanModId);
        Set<String> modSet = registeredMediaByMod.computeIfAbsent(cleanModId, k -> Collections.newSetFromMap(new ConcurrentHashMap<>()));
        for (String url : urls) {
            if (url != null) {
                String trimmed = url.trim();
                String lower = trimmed.toLowerCase(Locale.ROOT);
                if (lower.startsWith("http://") || lower.startsWith("https://")) {
                    modSet.add(trimmed);
                }
            }
        }
    }

    public static void registerMedia(String modId, String... urls) {
        if (urls != null && urls.length > 0) {
            registerMedia(modId, Arrays.asList(urls));
        }
    }

    public static boolean isFFmpegRequired() {
        return !requiredFFmpegMods.isEmpty();
    }

    public static Set<String> getRegisteredMedia(String modId) {
        if (modId == null) return Collections.emptySet();
        Set<String> set = registeredMediaByMod.get(modId.toLowerCase(Locale.ROOT));
        return set != null ? Collections.unmodifiableSet(new LinkedHashSet<>(set)) : Collections.emptySet();
    }

    public static Map<String, Set<String>> getAllRegisteredMedia() {
        Map<String, Set<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> e : registeredMediaByMod.entrySet()) {
            copy.put(e.getKey(), Collections.unmodifiableSet(new LinkedHashSet<>(e.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }
}
