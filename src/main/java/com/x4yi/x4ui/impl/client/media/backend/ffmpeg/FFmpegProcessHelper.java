package com.x4yi.x4ui.impl.client.media.backend.ffmpeg;

import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.media.MediaPipeline;
import com.x4yi.x4ui.impl.client.resource.network.SecurityUtils;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class FFmpegProcessHelper {
    private static final Set<Process> ACTIVE_PROCESSES = ConcurrentHashMap.newKeySet();
    private static final File NULL_DEVICE = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
            ? new File("NUL")
            : new File("/dev/null");

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            for (Process p : ACTIVE_PROCESSES) {
                destroyQuietly(p);
            }
            ACTIVE_PROCESSES.clear();
        }, "UI-FFmpegShutdown"));
    }

    private FFmpegProcessHelper() {}

    public static final class ProbeResult {
        public final int width;
        public final int height;
        public final double duration;
        public final double frameRate;
        public final boolean hasAudio;

        public ProbeResult(int width, int height, double duration, double frameRate, boolean hasAudio) {
            this.width = width;
            this.height = height;
            this.duration = duration;
            this.frameRate = frameRate;
            this.hasAudio = hasAudio;
        }
    }

    public static File verifyCacheLocalFile(String path) throws IOException {
        if (path == null || path.trim().isEmpty()) {
            throw new IOException("Empty media path");
        }
        String trimmed = path.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            throw new SecurityException("Direct remote streaming is disabled; resolve media through MediaPipeline");
        }
        File cacheRoot = MediaPipeline.getInstance().getCacheRoot();
        File verified = SecurityUtils.verifyInsideRoot(cacheRoot, new File(trimmed));
        if (!verified.isFile() || verified.length() == 0L) {
            throw new IOException("Media file not found or empty: " + verified.getName());
        }
        return verified;
    }

    public static File getNullDevice() {
        return NULL_DEVICE;
    }

    public static void trackProcess(Process p) {
        if (p != null) {
            ACTIVE_PROCESSES.add(p);
        }
    }

    public static void untrackProcess(Process p) {
        if (p != null) {
            ACTIVE_PROCESSES.remove(p);
        }
    }

    public static String runWithTimeout(List<String> cmd, int timeoutSeconds, boolean captureOutput) throws IOException, InterruptedException {
        return runWithTimeout(cmd, timeoutSeconds, captureOutput, false);
    }

    public static String runWithTimeout(List<String> cmd, int timeoutSeconds, boolean captureOutput, boolean requireZeroExit) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        if (!captureOutput) {
            pb.redirectOutput(NULL_DEVICE);
        }
        Process p = pb.start();
        trackProcess(p);
        final ByteArrayOutputStream captured = captureOutput ? new ByteArrayOutputStream() : null;
        Thread drainer = null;
        if (captureOutput) {
            drainer = new Thread(() -> {
                byte[] buf = new byte[4096];
                try (InputStream in = p.getInputStream()) {
                    int n;
                    int total = 0;
                    while ((n = in.read(buf)) != -1) {
                        if (total < 262144) {
                            captured.write(buf, 0, Math.min(n, 262144 - total));
                            total += n;
                        }
                    }
                } catch (IOException ignored) {
                }
            }, "UI-FFmpegDrainer");
            drainer.setDaemon(true);
            drainer.start();
        }
        try {
            boolean finished = p.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                destroyQuietly(p);
                throw new IOException("FFmpeg process timed out after " + timeoutSeconds + "s");
            }
            if (drainer != null) {
                drainer.join(1000L);
            }
            if (requireZeroExit && p.exitValue() != 0) {
                throw new IOException("FFmpeg exited with code " + p.exitValue());
            }
            return captured != null ? new String(captured.toByteArray(), StandardCharsets.UTF_8) : "";
        } finally {
            destroyQuietly(p);
            untrackProcess(p);
        }
    }

    public static ProbeResult probeVideo(File ffmpeg, File localFile) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpeg.getAbsolutePath());
        cmd.add("-protocol_whitelist");
        cmd.add("file");
        cmd.add("-i");
        cmd.add("file:" + localFile.getCanonicalPath());
        String output = runWithTimeout(cmd, MediaConfig.FFMPEG_PROBE_TIMEOUT_SEC, true);
        int w = 0;
        int h = 0;
        double fps = MediaConfig.DEFAULT_FRAME_RATE;
        double duration = -1.0;
        boolean hasAudio = output.contains("Audio:");
        boolean parsedVideo = false;
        String[] lines = output.split("\\r?\\n");
        for (String line : lines) {
            if (!parsedVideo) {
                int vidIdx = line.indexOf("Video:");
                if (vidIdx >= 0) {
                    parsedVideo = true;
                    String videoInfo = line.substring(vidIdx + 6);
                    String[] parts = videoInfo.split(",");
                    for (String part : parts) {
                        String trimmed = part.trim();
                        if (w == 0 && h == 0 && trimmed.contains("x")) {
                            String clean = trimmed.split("\\s+")[0];
                            if (clean.matches("\\d+x\\d+")) {
                                String[] dims = clean.split("x");
                                try {
                                    int pw = Integer.parseInt(dims[0]);
                                    int ph = Integer.parseInt(dims[1]);
                                    if (pw > 0 && ph > 0) {
                                        w = pw;
                                        h = ph;
                                    }
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }
                        if (trimmed.contains("fps")) {
                            String fpsStr = trimmed.split("\\s+")[0];
                            try {
                                double parsed = Double.parseDouble(fpsStr);
                                if (Double.isFinite(parsed) && parsed >= MediaConfig.MIN_FRAME_RATE && parsed <= MediaConfig.MAX_FRAME_RATE) {
                                    fps = parsed;
                                }
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                }
            }
            if (duration < 0.0) {
                int durIdx = line.indexOf("Duration:");
                if (durIdx >= 0) {
                    String rest = line.substring(durIdx + 9);
                    int comma = rest.indexOf(',');
                    String durStr = (comma >= 0 ? rest.substring(0, comma) : rest).trim();
                    String[] time = durStr.split(":");
                    if (time.length == 3) {
                        try {
                            double hours = Double.parseDouble(time[0]);
                            double mins = Double.parseDouble(time[1]);
                            double secs = Double.parseDouble(time[2]);
                            double total = hours * 3600.0 + mins * 60.0 + secs;
                            if (Double.isFinite(total) && total > 0.0) {
                                duration = total;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return new ProbeResult(w, h, duration, fps, hasAudio);
    }

    public static void destroyQuietly(Process p) {
        if (p == null) return;
        closeQuietly(p.getInputStream());
        closeQuietly(p.getOutputStream());
        closeQuietly(p.getErrorStream());
        p.destroy();
        if (p.isAlive()) {
            p.destroyForcibly();
        }
    }

    public static void closeQuietly(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException ignored) {
        }
    }
}
