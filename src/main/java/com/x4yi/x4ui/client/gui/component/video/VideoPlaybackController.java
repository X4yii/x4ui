package com.x4yi.x4ui.client.gui.component.video;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.api.client.media.IVideoDecoder;
import com.x4yi.x4ui.api.client.media.VideoFrame;
import com.x4yi.x4ui.common.platform.PlatformBridge;
import com.x4yi.x4ui.impl.client.gui.GLGraphics;
import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.media.MediaManager;
import com.x4yi.x4ui.impl.client.media.MediaPipeline;
import com.x4yi.x4ui.impl.client.media.MediaPlayer;
import com.x4yi.x4ui.impl.client.media.backend.ffmpeg.DirectMemoryVideoDecoder;
import com.x4yi.x4ui.impl.client.media.backend.ffmpeg.FFmpegAudioDecoder;
import com.x4yi.x4ui.impl.client.media.backend.jcodec.JCodecVideoDecoder;
import net.minecraft.client.Minecraft;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class VideoPlaybackController {
    private final Object lifecycleLock = new Object();
    private final MediaPlayer mediaPlayer = new MediaPlayer();
    private final AtomicInteger loadGeneration = new AtomicInteger(0);
    private volatile boolean destroyed = false;
    private volatile boolean playWhenReady = false;
    private volatile String videoError = null;
    private int glTextureId = -1;
    private boolean hasUploadedFirstFrame = false;
    private double lastUploadedPts = -1.0;
    private ByteBuffer directUploadRaw = null;
    private IntBuffer directUploadBuffer = null;

    private String modId = MediaConfig.DEFAULT_MOD_ID;
    private String videoUrl;
    private float audioVolume = 1.0f;
    private boolean audioMuted = false;
    private boolean audioEnabled = true;

    private BiConsumer<String, Integer> statusCallback;
    private Consumer<String> errorCallback;

    public MediaPlayer getMediaPlayer() { return mediaPlayer; }
    public String getVideoUrl() { return videoUrl; }
    public String getVideoError() { return videoError; }
    public int getGlTextureId() { return glTextureId; }
    public boolean hasUploadedFirstFrame() { return hasUploadedFirstFrame; }
    public boolean isPlaying() { return mediaPlayer.isPlaying() || playWhenReady; }
    public float getAudioVolume() { return audioVolume; }
    public boolean isAudioMuted() { return audioMuted; }
    public boolean isAudioEnabled() { return audioEnabled; }

    public void setModId(String modId) {
        this.modId = (modId != null && !modId.trim().isEmpty()) ? modId.trim() : MediaConfig.DEFAULT_MOD_ID;
    }

    public void setCallbacks(BiConsumer<String, Integer> statusCallback, Consumer<String> errorCallback) {
        this.statusCallback = statusCallback;
        this.errorCallback = errorCallback;
    }

    public void setVideoUrl(String url) {
        this.videoUrl = url;
        reset();
    }

    public void setVolume(float volume) {
        this.audioVolume = Math.max(0.0f, Math.min(1.0f, volume));
        if (mediaPlayer.getAudioDecoder() != null) {
            mediaPlayer.getAudioDecoder().setVolume(this.audioVolume);
        }
    }

    public void setMuted(boolean muted) {
        this.audioMuted = muted;
        if (mediaPlayer.getAudioDecoder() != null) {
            mediaPlayer.getAudioDecoder().setMuted(muted);
        }
    }

    public void setAudioEnabled(boolean enabled) {
        this.audioEnabled = enabled;
    }

    public void play() {
        boolean shouldInit = false;
        synchronized (lifecycleLock) {
            if (destroyed) return;
            playWhenReady = true;
            if (mediaPlayer.getVideoDecoder() != null) {
                mediaPlayer.play();
            } else if (videoUrl != null) {
                shouldInit = true;
            }
        }
        if (shouldInit) {
            initVideo();
        }
    }

    public void pause() {
        synchronized (lifecycleLock) {
            playWhenReady = false;
            mediaPlayer.pause();
        }
    }

    public void destroy() {
        synchronized (lifecycleLock) {
            destroyed = true;
            loadGeneration.incrementAndGet();
            resetLocked();
        }
    }

    public void reset() {
        synchronized (lifecycleLock) {
            resetLocked();
        }
    }

    private void resetLocked() {
        loadGeneration.incrementAndGet();
        playWhenReady = false;
        mediaPlayer.stop();
        if (directUploadRaw != null) {
            PlatformBridge.cleanDirectBuffer(directUploadRaw);
            directUploadRaw = null;
        }
        directUploadBuffer = null;
        if (glTextureId != -1) {
            final int toDelete = glTextureId;
            glTextureId = -1;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null) {
                if (mc.isCallingFromMinecraftThread()) {
                    GLGraphics.INSTANCE.deleteTexture(toDelete);
                } else {
                    mc.addScheduledTask(() -> GLGraphics.INSTANCE.deleteTexture(toDelete));
                }
            }
        }
        hasUploadedFirstFrame = false;
        lastUploadedPts = -1.0;
    }

    public void updateFrameTexture(IGraphics gfx) {
        synchronized (lifecycleLock) {
            IVideoDecoder decoder = mediaPlayer.getVideoDecoder();
            if (destroyed || !mediaPlayer.isPlaying() || decoder == null || glTextureId == -1) return;
            long currentTimeMs = (long) (mediaPlayer.getPlaybackTimeSec() * 1000.0);
            VideoFrame frame = decoder.getNextFrame(currentTimeMs);
            if (frame == null || (frame.pts == lastUploadedPts && hasUploadedFirstFrame)) return;
            if (decoder instanceof DirectMemoryVideoDecoder) {
                DirectMemoryVideoDecoder dmvd = (DirectMemoryVideoDecoder) decoder;
                if (dmvd.uploadCurrentFrame(gfx, glTextureId)) {
                    hasUploadedFirstFrame = true;
                    lastUploadedPts = frame.pts;
                }
            } else if (frame.pixels != null) {
                int count = frame.pixels.length;
                if (directUploadBuffer == null || directUploadBuffer.capacity() < count) {
                    if (directUploadRaw != null) {
                        PlatformBridge.cleanDirectBuffer(directUploadRaw);
                    }
                    directUploadRaw = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder());
                    directUploadBuffer = directUploadRaw.asIntBuffer();
                }
                directUploadBuffer.clear();
                directUploadBuffer.put(frame.pixels);
                directUploadBuffer.flip();
                gfx.uploadBgraSubImage(glTextureId, decoder.getVideoWidth(), decoder.getVideoHeight(), directUploadBuffer);
                hasUploadedFirstFrame = true;
                lastUploadedPts = frame.pts;
                if (decoder instanceof JCodecVideoDecoder) {
                    ((JCodecVideoDecoder) decoder).popFrame();
                }
            }
        }
    }

    private void notifyStatus(String status, int percent) {
        BiConsumer<String, Integer> cb = this.statusCallback;
        if (cb != null) cb.accept(status, percent);
    }

    private void reportError(String msg, Throwable cause) {
        String finalMsg = (msg != null && !msg.isEmpty()) ? msg : "Unknown video playback error";
        this.videoError = finalMsg;
        this.playWhenReady = false;
        if (X4UIMeta.getLogger() != null) {
            if (cause != null) {
                X4UIMeta.getLogger().warn("[X4UI Video] {}: {}", finalMsg, cause.getMessage());
            } else {
                X4UIMeta.getLogger().warn("[X4UI Video] {}", finalMsg);
            }
        }
        Minecraft mc = Minecraft.getMinecraft();
        Runnable uiUpdate = () -> {
            notifyStatus("Error: " + finalMsg, -1);
            Consumer<String> cb = this.errorCallback;
            if (cb != null) cb.accept(finalMsg);
        };
        if (mc != null) {
            mc.addScheduledTask(uiUpdate);
        } else {
            uiUpdate.run();
        }
    }

    private void initVideo() {
        if (videoUrl == null || destroyed) return;
        final int gen = loadGeneration.incrementAndGet();
        this.videoError = null;
        notifyStatus("Loading", -1);
        MediaPipeline.getInstance().obtainMedia(modId, videoUrl, (status, percent) -> {
            if (destroyed || loadGeneration.get() != gen) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null) {
                mc.addScheduledTask(() -> {
                    if (!destroyed && loadGeneration.get() == gen) {
                        notifyStatus(status, percent);
                    }
                });
            }
        }).whenCompleteAsync((file, err) -> {
            if (destroyed || loadGeneration.get() != gen) return;
            if (err != null) {
                reportError(err.getMessage() != null ? err.getMessage() : "Download/cache failed", err);
                return;
            }
            if (file == null || !file.exists()) {
                reportError("Resolved media file does not exist", null);
                return;
            }
            String localPath = file.getAbsolutePath();
            IVideoDecoder decoder = null;
            FFmpegAudioDecoder audioDecoder = null;
            try {
                boolean useFfmpeg = MediaManager.isFFmpegAvailable();
                decoder = useFfmpeg ? new DirectMemoryVideoDecoder() : new JCodecVideoDecoder();
                decoder.init(localPath);
                if (destroyed || loadGeneration.get() != gen) {
                    decoder.close();
                    return;
                }
                if (decoder.isError()) {
                    String errMsg = decoder.getErrorMessage();
                    decoder.close();
                    reportError(errMsg, null);
                    return;
                }
                if (audioEnabled && useFfmpeg) {
                    try {
                        audioDecoder = new FFmpegAudioDecoder();
                        audioDecoder.setVolume(audioVolume);
                        audioDecoder.setMuted(audioMuted);
                        audioDecoder.init(localPath);
                        if (destroyed || loadGeneration.get() != gen) {
                            audioDecoder.close();
                            decoder.close();
                            return;
                        }
                        if (audioDecoder.isError()) {
                            audioDecoder.close();
                            audioDecoder = null;
                        }
                    } catch (Exception audioEx) {
                        if (audioDecoder != null) {
                            audioDecoder.close();
                            audioDecoder = null;
                        }
                    }
                }
                final IVideoDecoder readyVideo = decoder;
                final FFmpegAudioDecoder readyAudio = audioDecoder;
                Minecraft mc = Minecraft.getMinecraft();
                Runnable attach = () -> {
                    boolean attached = false;
                    synchronized (lifecycleLock) {
                        if (!destroyed && loadGeneration.get() == gen) {
                            notifyStatus(null, -1);
                            mediaPlayer.setVideoDecoder(readyVideo);
                            if (readyAudio != null) {
                                mediaPlayer.setAudioDecoder(readyAudio);
                            }
                            int w = readyVideo.getVideoWidth();
                            int h = readyVideo.getVideoHeight();
                            if (w > 0 && h > 0) {
                                if (glTextureId != -1) {
                                    GLGraphics.INSTANCE.deleteTexture(glTextureId);
                                }
                                glTextureId = GLGraphics.INSTANCE.createBgraTexture(w, h);
                                hasUploadedFirstFrame = false;
                            }
                            if (playWhenReady) {
                                mediaPlayer.play();
                            }
                            attached = true;
                        }
                    }
                    if (!attached) {
                        if (readyAudio != null) readyAudio.close();
                        readyVideo.close();
                    }
                };
                if (mc != null) {
                    mc.addScheduledTask(attach);
                } else {
                    attach.run();
                }
            } catch (Exception e) {
                if (audioDecoder != null) audioDecoder.close();
                if (decoder != null) decoder.close();
                if (!destroyed && loadGeneration.get() == gen) {
                    reportError(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName(), e);
                }
            }
        }, MediaPipeline.getInstance().getInitExecutor());
    }
}
