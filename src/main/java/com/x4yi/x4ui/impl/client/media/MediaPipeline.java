package com.x4yi.x4ui.impl.client.media;

import com.x4yi.x4ui.impl.client.media.backend.ffmpeg.FFmpegProcessHelper;
import com.x4yi.x4ui.impl.client.resource.network.SecurityUtils;
import net.minecraft.client.Minecraft;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MediaPipeline {
    private static final MediaPipeline INSTANCE = new MediaPipeline();
    private final File cacheRoot;
    private final ExecutorService pipelineExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "UI-MediaPipeline");
        t.setDaemon(true);
        return t;
    });
    private final ExecutorService initExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "UI-MediaInit");
        t.setDaemon(true);
        return t;
    });
    private final ConcurrentHashMap<String, CompletableFuture<File>> inFlight = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, List<MediaProgressListener>> inFlightListeners = new ConcurrentHashMap<>();
    private final List<PreloadTask> pendingPreloadTasks = new CopyOnWriteArrayList<>();

    public interface MediaProgressListener {
        void onProgress(String status, int percent);
    }

    public static class PreloadTask {
        public final String modId;
        public final String url;
        public final String fileName;
        public volatile boolean finished = false;
        public volatile boolean failed = false;
        public volatile String status = "Queued";

        public PreloadTask(String modId, String url) {
            this.modId = modId;
            this.url = url;
            int lastSlash = url.lastIndexOf('/');
            this.fileName = (lastSlash >= 0 && lastSlash < url.length() - 1) ? url.substring(lastSlash + 1) : "video.mp4";
        }
    }

    private MediaPipeline() {
        Minecraft mc = Minecraft.getMinecraft();
        File mcDir = (mc != null && mc.mcDataDir != null) ? mc.mcDataDir : new File(".");
        this.cacheRoot = new File(mcDir, MediaConfig.CACHE_DIR_RELATIVE);
        if (!cacheRoot.exists()) {
            cacheRoot.mkdirs();
        }
        cleanTemporaryFiles();
    }

    public static MediaPipeline getInstance() {
        return INSTANCE;
    }

    public File getCacheRoot() {
        return cacheRoot;
    }

    public ExecutorService getInitExecutor() {
        return initExecutor;
    }

    public void clearPendingPreloadTasks() {
        pendingPreloadTasks.clear();
    }

    public void cleanCache(String modId, int daysOld) {
        try {
            String safeModId = SecurityUtils.sanitizeModId(modId);
            File dir = SecurityUtils.resolveSafeChild(cacheRoot, safeModId);
            if (!dir.exists() || !dir.isDirectory()) return;
            long cutoff = System.currentTimeMillis() - (Math.max(0, daysOld) * MediaConfig.MILLIS_PER_DAY);
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.lastModified() < cutoff) {
                        f.delete();
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void cleanTemporaryFiles() {
        try {
            File[] modDirs = cacheRoot.listFiles(File::isDirectory);
            if (modDirs != null) {
                for (File dir : modDirs) {
                    File[] tmps = dir.listFiles((d, name) -> name.endsWith(".tmp"));
                    if (tmps != null) {
                        for (File tmp : tmps) {
                            tmp.delete();
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public void enqueuePreloads(Map<String, Set<String>> mediaMap) {
        if (mediaMap == null || mediaMap.isEmpty()) return;
        for (Map.Entry<String, Set<String>> entry : mediaMap.entrySet()) {
            String modId = entry.getKey();
            for (String url : entry.getValue()) {
                PreloadTask task = new PreloadTask(modId, url);
                pendingPreloadTasks.add(task);
                obtainMedia(modId, url, (status, percent) ->
                        task.status = status + (percent >= 0 ? " (" + percent + "%)" : "")
                ).whenComplete((file, err) -> {
                    if (err != null) {
                        task.failed = true;
                        task.status = "Failed";
                    } else {
                        task.finished = true;
                        task.status = "Ready";
                    }
                });
            }
        }
    }

    public List<PreloadTask> getPendingPreloadTasks() {
        return pendingPreloadTasks;
    }

    public CompletableFuture<File> obtainMedia(String modId, String urlStr) {
        return obtainMedia(modId, urlStr, null);
    }

    public CompletableFuture<File> obtainMedia(String modId, String urlStr, MediaProgressListener listener) {
        if (urlStr == null || urlStr.trim().isEmpty()) {
            CompletableFuture<File> failed = new CompletableFuture<>();
            failed.completeExceptionally(new IllegalArgumentException("URL cannot be null or empty"));
            return failed;
        }
        String trimmed = urlStr.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        boolean isHttp = lower.startsWith("http://") || lower.startsWith("https://");
        if (!isHttp) {
            try {
                File verified = FFmpegProcessHelper.verifyCacheLocalFile(trimmed);
                return CompletableFuture.completedFuture(verified);
            } catch (Exception e) {
                CompletableFuture<File> failed = new CompletableFuture<>();
                failed.completeExceptionally(e);
                return failed;
            }
        }
        String hash = SecurityUtils.sha256Hex(trimmed);
        String safeModId = SecurityUtils.sanitizeModId(modId);
        String flightKey = safeModId + ":" + hash;
        File modDir;
        File optFile;
        try {
            modDir = SecurityUtils.resolveSafeChild(cacheRoot, safeModId);
            if (!modDir.exists()) {
                modDir.mkdirs();
            }
            optFile = SecurityUtils.resolveSafeChild(modDir, hash + "_opt.mp4");
        } catch (Exception e) {
            CompletableFuture<File> failed = new CompletableFuture<>();
            failed.completeExceptionally(e);
            return failed;
        }
        if (optFile.exists() && optFile.length() > MediaConfig.MIN_EXECUTABLE_BYTES) {
            if (listener != null) listener.onProgress("Cached", 100);
            return CompletableFuture.completedFuture(optFile);
        }
        CompletableFuture<File> newFuture = new CompletableFuture<>();
        List<MediaProgressListener> listenerList = new CopyOnWriteArrayList<>();
        if (listener != null) listenerList.add(listener);
        CompletableFuture<File> existing = inFlight.putIfAbsent(flightKey, newFuture);
        if (existing != null) {
            if (listener != null) {
                List<MediaProgressListener> existingListeners = inFlightListeners.get(flightKey);
                if (existingListeners != null) existingListeners.add(listener);
            }
            return existing;
        }
        inFlightListeners.put(flightKey, listenerList);
        MediaProgressListener wrappedListener = (status, percent) -> {
            if (listener != null) listener.onProgress(status, percent);
            for (MediaProgressListener l : listenerList) {
                try {
                    l.onProgress(status, percent);
                } catch (Exception ignored) {
                }
            }
        };
        pipelineExecutor.submit(() -> {
            File rawTmp = new File(modDir, hash + ".download.tmp");
            File transcodeTmp = new File(modDir, hash + ".transcode.tmp");
            try {
                wrappedListener.onProgress("Downloading", 0);
                downloadTo(trimmed, rawTmp, wrappedListener);
                wrappedListener.onProgress("Optimizing", -1);
                optimizeVideo(rawTmp, transcodeTmp);
                if (transcodeTmp.exists() && transcodeTmp.length() > MediaConfig.MIN_EXECUTABLE_BYTES) {
                    Files.move(transcodeTmp.toPath(), optFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    rawTmp.delete();
                } else if (rawTmp.exists() && rawTmp.length() > MediaConfig.MIN_EXECUTABLE_BYTES) {
                    Files.move(rawTmp.toPath(), optFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    throw new IOException("Downloaded media file is empty or missing");
                }
                wrappedListener.onProgress("Ready", 100);
                newFuture.complete(optFile);
            } catch (Throwable e) {
                if (rawTmp.exists()) rawTmp.delete();
                if (transcodeTmp.exists()) transcodeTmp.delete();
                newFuture.completeExceptionally(e);
            } finally {
                inFlight.remove(flightKey, newFuture);
                inFlightListeners.remove(flightKey, listenerList);
            }
        });
        return newFuture;
    }

    private void downloadTo(String urlStr, File destination, MediaProgressListener listener) throws Exception {
        HttpURLConnection conn = SecurityUtils.openValidatedHttpConnection(urlStr);
        try {
            long contentLength = conn.getContentLengthLong();
            if (contentLength > SecurityUtils.MAX_DOWNLOAD_BYTES) {
                throw new IOException("Remote media exceeds max allowed size (" + contentLength + " bytes)");
            }
            try (InputStream is = conn.getInputStream();
                 FileOutputStream fos = new FileOutputStream(destination)) {
                byte[] buffer = new byte[MediaConfig.STREAM_COPY_BUFFER_BYTES];
                long totalRead = 0;
                int r;
                int lastPercent = -1;
                while ((r = is.read(buffer)) != -1) {
                    totalRead += r;
                    if (totalRead > SecurityUtils.MAX_DOWNLOAD_BYTES) {
                        throw new IOException("Download exceeded max allowed size");
                    }
                    fos.write(buffer, 0, r);
                    if (contentLength > 0 && listener != null) {
                        int percent = (int) ((totalRead * 100) / contentLength);
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            listener.onProgress("Downloading", percent);
                        }
                    }
                }
            }
        } finally {
            conn.disconnect();
        }
    }

    private void optimizeVideo(File source, File destination) {
        File ffmpeg = MediaManager.getFfmpegExecutable();
        if (ffmpeg == null || !ffmpeg.exists() || !ffmpeg.canExecute()) {
            copyFallback(source, destination);
            return;
        }
        try {
            FFmpegProcessHelper.ProbeResult probe = FFmpegProcessHelper.probeVideo(ffmpeg, source);
            List<String> cmd = new ArrayList<>();
            cmd.add(ffmpeg.getAbsolutePath());
            cmd.add("-y");
            cmd.add("-loglevel"); cmd.add("quiet");
            cmd.add("-protocol_whitelist"); cmd.add("file");
            cmd.add("-i"); cmd.add("file:" + source.getCanonicalPath());
            cmd.add("-vf");
            cmd.add("scale='min(" + MediaConfig.MAX_VIDEO_WIDTH + ",iw)':'min(" + MediaConfig.MAX_VIDEO_HEIGHT + ",ih)':force_original_aspect_ratio=decrease,pad=ceil(iw/2)*2:ceil(ih/2)*2");
            cmd.add("-c:v"); cmd.add("libx264");
            cmd.add("-profile:v"); cmd.add("baseline");
            cmd.add("-level"); cmd.add("3.1");
            cmd.add("-preset"); cmd.add("veryfast");
            cmd.add("-crf"); cmd.add(String.valueOf(MediaConfig.FFMPEG_CRF));
            cmd.add("-pix_fmt"); cmd.add("yuv420p");
            if (probe.hasAudio) {
                cmd.add("-c:a"); cmd.add("aac");
                cmd.add("-b:a"); cmd.add(MediaConfig.FFMPEG_AUDIO_BITRATE);
                cmd.add("-ar"); cmd.add(String.valueOf(MediaConfig.AUDIO_SAMPLE_RATE));
            } else {
                cmd.add("-an");
            }
            cmd.add("-movflags"); cmd.add("+faststart");
            cmd.add("-threads"); cmd.add("2");
            cmd.add("-f"); cmd.add("mp4");
            cmd.add(destination.getAbsolutePath());
            FFmpegProcessHelper.runWithTimeout(cmd, MediaConfig.FFMPEG_TRANSCODE_TIMEOUT_SEC, false);
            FFmpegProcessHelper.runWithTimeout(cmd, MediaConfig.FFMPEG_TRANSCODE_TIMEOUT_SEC, false, true);
        } catch (Exception e) {
            copyFallback(source, destination);
        }
    }

    private static void copyFallback(File source, File destination) {
        try {
            FileUtils.copyFile(source, destination);
        } catch (Exception ignored) {
        }
    }
}
