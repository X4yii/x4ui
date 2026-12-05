package com.x4yi.x4ui.impl.client.resource;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.common.network.NetworkConfig;
import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.resource.network.SecurityUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class RemoteImageLoader {
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "UI-RemoteImageLoader");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, List<Consumer<ResourceLocation>>> IN_FLIGHT = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation> LRU_CACHE = new LinkedHashMap<String, ResourceLocation>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            if (size() > MediaConfig.MAX_CACHED_REMOTE_TEXTURES) {
                evictTexture(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    private RemoteImageLoader() {}

    public static ResourceLocation getCached(String url) {
        if (url == null || url.trim().isEmpty()) return null;
        String key = SecurityUtils.sha256Hex(url.trim());
        synchronized (LRU_CACHE) {
            return LRU_CACHE.get(key);
        }
    }

    public static void loadAsync(String url, Consumer<ResourceLocation> onReady) {
        if (url == null || url.trim().isEmpty()) return;
        final String trimmed = url.trim();
        final String key = SecurityUtils.sha256Hex(trimmed);
        boolean shouldLaunch = false;
        ResourceLocation cachedHit = null;
        synchronized (LRU_CACHE) {
            cachedHit = LRU_CACHE.get(key);
            if (cachedHit == null) {
                List<Consumer<ResourceLocation>> waiters = IN_FLIGHT.get(key);
                if (waiters != null) {
                    if (onReady != null) waiters.add(onReady);
                    return;
                }
                waiters = new ArrayList<>();
                if (onReady != null) waiters.add(onReady);
                IN_FLIGHT.put(key, waiters);
                shouldLaunch = true;
            }
        }
        if (cachedHit != null) {
            if (onReady != null) {
                try {
                    onReady.accept(cachedHit);
                } catch (Exception ignored) {
                }
            }
            return;
        }
        if (!shouldLaunch) return;
        EXECUTOR.submit(() -> {
            boolean scheduled = false;
            try {
                byte[] imageBytes = fetchOrReadCachedBytes(trimmed, key);
                BufferedImage img = decodeBoundedImage(imageBytes);
                if (img == null) return;
                Minecraft mc = Minecraft.getMinecraft();
                if (mc == null) return;
                scheduled = true;
                mc.addScheduledTask(() -> {
                    List<Consumer<ResourceLocation>> waiters;
                    ResourceLocation loc = null;
                    try {
                        TextureManager tm = mc.getTextureManager();
                        if (tm != null) {
                            loc = new ResourceLocation(X4UIMeta.MODID, "remote_img/" + key);
                            tm.deleteTexture(loc);
                            tm.loadTexture(loc, new DynamicTexture(img));
                        }
                    } finally {
                        synchronized (LRU_CACHE) {
                            if (loc != null) {
                                LRU_CACHE.put(key, loc);
                            }
                            waiters = IN_FLIGHT.remove(key);
                        }
                    }
                    if (loc != null && waiters != null) {
                        for (Consumer<ResourceLocation> cb : waiters) {
                            try {
                                cb.accept(loc);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                });
            } catch (Exception e) {
                if (X4UIMeta.getLogger() != null) {
                    X4UIMeta.getLogger().warn("Failed to load remote image: {}", e.getMessage());
                }
            } finally {
                if (!scheduled) {
                    synchronized (LRU_CACHE) {
                        IN_FLIGHT.remove(key);
                    }
                }
            }
        });
    }

    private static byte[] fetchOrReadCachedBytes(String url, String key) throws IOException {
        Minecraft mc = Minecraft.getMinecraft();
        File mcDir = (mc != null && mc.mcDataDir != null) ? mc.mcDataDir : new File(".");
        File cacheDir = new File(mcDir, MediaConfig.IMAGE_CACHE_DIR_RELATIVE);
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        File cacheFile = SecurityUtils.resolveSafeChild(cacheDir, key + ".img");
        if (cacheFile.exists() && cacheFile.length() > 0 && cacheFile.length() <= NetworkConfig.MAX_IMAGE_DOWNLOAD_BYTES) {
            return Files.readAllBytes(cacheFile.toPath());
        }
        HttpURLConnection conn = SecurityUtils.openValidatedHttpConnection(url);
        try {
            long contentLength = conn.getContentLengthLong();
            if (contentLength > NetworkConfig.MAX_IMAGE_DOWNLOAD_BYTES) {
                throw new IOException("Image exceeds maximum allowed size");
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[MediaConfig.STREAM_COPY_BUFFER_BYTES];
            long total = 0;
            try (InputStream in = conn.getInputStream()) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > NetworkConfig.MAX_IMAGE_DOWNLOAD_BYTES) {
                        throw new IOException("Image stream exceeded maximum allowed size");
                    }
                    out.write(buf, 0, n);
                }
            }
            byte[] data = out.toByteArray();
            File tmpFile = SecurityUtils.resolveSafeChild(cacheDir, key + ".tmp");
            try {
                try (FileOutputStream fos = new FileOutputStream(tmpFile)) {
                    fos.write(data);
                }
                try {
                    Files.move(tmpFile.toPath(), cacheFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmpFile.toPath(), cacheFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ignored) {
                tmpFile.delete();
            }
            return data;
        } finally {
            conn.disconnect();
        }
    }

    private static BufferedImage decodeBoundedImage(byte[] data) throws IOException {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            if (iis == null) return null;
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) return null;
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w <= 0 || h <= 0 || w > MediaConfig.MAX_IMAGE_WIDTH || h > MediaConfig.MAX_IMAGE_HEIGHT
                        || ((long) w * (long) h) > MediaConfig.MAX_IMAGE_PIXELS) {
                    throw new IOException("Image dimensions exceed allowed limits: " + w + "x" + h);
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private static void evictTexture(ResourceLocation loc) {
        if (loc == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return;
        Runnable deleteTask = () -> {
            if (mc.getTextureManager() != null) {
                mc.getTextureManager().deleteTexture(loc);
            }
        };
        if (mc.isCallingFromMinecraftThread()) {
            deleteTask.run();
        } else {
            mc.addScheduledTask(deleteTask);
        }
    }
}
