package com.x4yi.x4ui.impl.client.media;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.impl.client.media.backend.ffmpeg.FFmpegProcessHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@SideOnly(Side.CLIENT)
public class MediaManager {
    private static final AtomicBoolean mediaEngineRequired = new AtomicBoolean(false);
    private static final AtomicBoolean downloadFinished = new AtomicBoolean(false);
    private static final AtomicInteger downloadProgress = new AtomicInteger(0);
    private static volatile String downloadStatus = "";
    private static File binDir;
    private static volatile File ffmpegExecutable;
    private static volatile String ffmpegSource = "not-found";

    public static void requireMediaEngine() {
        if (!mediaEngineRequired.compareAndSet(false, true)) return;
        Thread downloader = new Thread(MediaManager::downloadFFmpegProcess, "UI-FFmpeg-Resolver");
        downloader.setDaemon(true);
        downloader.start();
    }

    public static void setBinDir(File minecraftDir) {
        if (minecraftDir != null) {
            binDir = new File(minecraftDir, MediaConfig.BIN_DIR_RELATIVE);
        }
        resolveFFmpegExecutable();
    }

    public static synchronized File resolveFFmpegExecutable() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        boolean isWindows = os.contains("win");
        String exeName = isWindows ? "ffmpeg.exe" : "ffmpeg";

        String propOverride = System.getProperty(MediaConfig.PROP_FFMPEG_PATH);
        if (propOverride != null && !propOverride.trim().isEmpty()) {
            File f = new File(propOverride.trim());
            if (isVerifiedFFmpeg(f)) {
                ffmpegExecutable = f;
                ffmpegSource = "system-property";
                return f;
            }
        }
        String envOverride = System.getenv(MediaConfig.ENV_FFMPEG_PATH);
        if (envOverride != null && !envOverride.trim().isEmpty()) {
            File f = new File(envOverride.trim());
            if (isVerifiedFFmpeg(f)) {
                ffmpegExecutable = f;
                ffmpegSource = "env-var";
                return f;
            }
        }

        String pathEnv = System.getenv("PATH");
        if (pathEnv != null && !pathEnv.isEmpty()) {
            String[] dirs = pathEnv.split(File.pathSeparator);
            for (String dir : dirs) {
                if (dir == null || dir.trim().isEmpty()) continue;
                File candidate = new File(dir.trim(), exeName);
                if (isVerifiedFFmpeg(candidate)) {
                    ffmpegExecutable = candidate;
                    ffmpegSource = "system-path";
                    return candidate;
                }
            }
        }

        for (File candidate : getOsCandidatePaths(os, exeName)) {
            if (isVerifiedFFmpeg(candidate)) {
                ffmpegExecutable = candidate;
                ffmpegSource = "os-location";
                return candidate;
            }
        }

        if (binDir != null) {
            File fallback = new File(binDir, exeName);
            if (isVerifiedFFmpeg(fallback)) {
                ffmpegExecutable = fallback;
                ffmpegSource = "instance-bin";
                return fallback;
            }
        }

        ffmpegExecutable = null;
        ffmpegSource = "not-found";
        return null;
    }

    private static List<File> getOsCandidatePaths(String osLower, String exeName) {
        List<File> candidates = new ArrayList<>();
        String userHome = System.getProperty("user.home", "");
        if (osLower.contains("win")) {
            String localAppData = System.getenv("LOCALAPPDATA");
            String programFiles = System.getenv("ProgramFiles");
            String programFilesX86 = System.getenv("ProgramFiles(x86)");
            String programData = System.getenv("ProgramData");
            if (localAppData != null) {
                candidates.add(new File(localAppData, "Microsoft/WinGet/Links/" + exeName));
                candidates.add(new File(localAppData, "Programs/ffmpeg/bin/" + exeName));
            }
            if (!userHome.isEmpty()) {
                candidates.add(new File(userHome, "scoop/shims/" + exeName));
            }
            if (programData != null) {
                candidates.add(new File(programData, "chocolatey/bin/" + exeName));
            }
            candidates.add(new File("C:/ffmpeg/bin/" + exeName));
            if (programFiles != null) {
                candidates.add(new File(programFiles, "ffmpeg/bin/" + exeName));
            }
            if (programFilesX86 != null) {
                candidates.add(new File(programFilesX86, "ffmpeg/bin/" + exeName));
            }
        } else if (osLower.contains("mac") || osLower.contains("darwin")) {
            candidates.add(new File("/opt/homebrew/bin/" + exeName));
            candidates.add(new File("/usr/local/bin/" + exeName));
            candidates.add(new File("/opt/local/bin/" + exeName));
            if (!userHome.isEmpty()) {
                candidates.add(new File(userHome, ".local/bin/" + exeName));
            }
        } else {
            candidates.add(new File("/usr/bin/" + exeName));
            candidates.add(new File("/usr/local/bin/" + exeName));
            candidates.add(new File("/snap/bin/" + exeName));
            candidates.add(new File("/var/lib/flatpak/exports/bin/" + exeName));
            candidates.add(new File("/home/linuxbrew/.linuxbrew/bin/" + exeName));
            if (!userHome.isEmpty()) {
                candidates.add(new File(userHome, ".local/bin/" + exeName));
            }
        }
        return candidates;
    }

    private static boolean isValidExecutable(File file) {
        return file != null && file.isFile() && file.length() > MediaConfig.MIN_EXECUTABLE_BYTES && file.canExecute();
    }

    private static boolean isVerifiedFFmpeg(File file) {
        if (!isValidExecutable(file)) {
            return false;
        }
        try {
            String output = FFmpegProcessHelper.runWithTimeout(
                    Arrays.asList(file.getAbsolutePath(), "-version"),
                    MediaConfig.FFMPEG_VERSION_TIMEOUT_SEC,
                    true
            );
            return output != null && output.toLowerCase(Locale.ROOT).contains("ffmpeg version");
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isFFmpegAvailable() {
        if (ffmpegExecutable == null) {
            resolveFFmpegExecutable();
        }
        return isValidExecutable(ffmpegExecutable);
    }

    public static String getFFmpegSource() {
        return ffmpegSource;
    }

    private static void downloadFFmpegProcess() {
        try {
            downloadStatus = "Locating OS FFmpeg...";
            downloadProgress.set(30);
            File resolved = resolveFFmpegExecutable();
            if (resolved != null) {
                downloadStatus = "FFmpeg found (" + ffmpegSource + ")";
                String hash = getSHA256(resolved);
                downloadProgress.set(100);
                if (X4UIMeta.getLogger() != null) {
                    X4UIMeta.getLogger().info("[X4UI Media] FFmpeg ready ({}): {} [sha256={}]", ffmpegSource, resolved.getAbsolutePath(), hash);
                }
            } else {
                downloadStatus = "FFmpeg not found on OS (JCodec fallback active)";
                downloadProgress.set(100);
                if (X4UIMeta.getLogger() != null) {
                    X4UIMeta.getLogger().warn("[X4UI Media] FFmpeg executable not found; video playback will fall back to JCodec.");
                }
            }
        } catch (Exception e) {
            if (X4UIMeta.getLogger() != null) {
                X4UIMeta.getLogger().warn("[X4UI Media] FFmpeg resolution failed: {}", e.getMessage());
            }
        } finally {
            downloadFinished.set(true);
        }
    }

    public static boolean isDownloadFinished() { return downloadFinished.get(); }
    public static int getDownloadProgress() { return downloadProgress.get(); }
    public static String getDownloadStatus() { return downloadStatus; }
    public static boolean isMediaEngineRequired() { return mediaEngineRequired.get(); }
    public static File getFfmpegExecutable() { return ffmpegExecutable; }

    private static String getSHA256(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] byteArray = new byte[8192];
            int bytesCount;
            while ((bytesCount = fis.read(byteArray)) != -1) {
                digest.update(byteArray, 0, bytesCount);
            }
            byte[] bytes = digest.digest();
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(Integer.toString((b & 0xff) + 0x100, 16).substring(1));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
