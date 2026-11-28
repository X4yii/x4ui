package com.x4yi.x4ui.impl.client.media.backend.ffmpeg;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.api.client.media.IVideoDecoder;
import com.x4yi.x4ui.api.client.media.VideoFrame;
import com.x4yi.x4ui.common.platform.PlatformBridge;
import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.media.MediaManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@SideOnly(Side.CLIENT)
public class DirectMemoryVideoDecoder implements IVideoDecoder {
    private static final ExecutorService SEEK_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "UI-VideoSeekWorker");
        t.setDaemon(true);
        return t;
    });

    private File localFile;
    private int width;
    private int height;
    private double duration = -1.0;
    private double frameRate = MediaConfig.DEFAULT_FRAME_RATE;
    private volatile boolean error = false;
    private volatile String errorMessage = null;
    private volatile boolean closed = false;
    private volatile boolean started = false;
    private final AtomicInteger activeReaders = new AtomicInteger(0);
    private ByteBuffer[] frameBuffers;
    private final int maxFrames = MediaConfig.DIRECT_FRAME_BUFFER_COUNT;
    private int head = 0;
    private int tail = 0;
    private volatile int size = 0;
    private double[] ptsBuffer;
    private VideoFrame currentFrameObj;
    private DecoderThread thread;
    private volatile double startSec = 0.0;
    private final AtomicInteger seekGeneration = new AtomicInteger(0);

    @Override
    public void init(String url) throws Exception {
        this.localFile = FFmpegProcessHelper.verifyCacheLocalFile(url);
        File ffmpeg = MediaManager.getFfmpegExecutable();
        if (ffmpeg == null || !ffmpeg.exists()) {
            throw new Exception("FFmpeg executable not found.");
        }
        try {
            FFmpegProcessHelper.ProbeResult probe = FFmpegProcessHelper.probeVideo(ffmpeg, localFile);
            this.width = probe.width;
            this.height = probe.height;
            this.duration = probe.duration;
            this.frameRate = probe.frameRate;
        } catch (Exception e) {
            setError("Failed to probe video: " + e.getMessage());
            return;
        }
        if (width <= 0 || height <= 0) {
            setError("Could not determine video dimensions");
            return;
        }
        double scaleW = width > MediaConfig.MAX_VIDEO_WIDTH ? (double) MediaConfig.MAX_VIDEO_WIDTH / width : 1.0;
        double scaleH = height > MediaConfig.MAX_VIDEO_HEIGHT ? (double) MediaConfig.MAX_VIDEO_HEIGHT / height : 1.0;
        double scale = Math.min(scaleW, scaleH);
        if (scale < 1.0) {
            width = Math.max(2, ((int) Math.floor(width * scale)) & ~1);
            height = Math.max(2, ((int) Math.floor(height * scale)) & ~1);
        }
        long pixels = (long) width * (long) height;
        if (pixels <= 0 || pixels > MediaConfig.MAX_VIDEO_PIXELS) {
            setError("Scaled video dimensions exceed limits");
            return;
        }
        int frameSize = (int) (pixels * 4L);
        ByteBuffer[] allocated = new ByteBuffer[maxFrames];
        try {
            for (int i = 0; i < maxFrames; i++) {
                allocated[i] = ByteBuffer.allocateDirect(frameSize).order(ByteOrder.LITTLE_ENDIAN);
            }
        } catch (Throwable t) {
            for (int i = 0; i < maxFrames; i++) {
                if (allocated[i] != null) {
                    PlatformBridge.cleanDirectBuffer(allocated[i]);
                    allocated[i] = null;
                }
            }
            setError("Failed to allocate video frame buffers: " + t.getMessage());
            return;
        }
        frameBuffers = allocated;
        ptsBuffer = new double[maxFrames];
        currentFrameObj = new VideoFrame();
        thread = new DecoderThread(startSec);
        thread.setDaemon(true);
    }

    public boolean uploadCurrentFrame(IGraphics gfx, int glTextureId) {
        synchronized (this) {
            if (closed || size <= 0 || frameBuffers == null) return false;
            ByteBuffer buf = frameBuffers[head];
            if (buf == null) return false;
            gfx.uploadBgraSubImage(glTextureId, width, height, buf);
            head = (head + 1) % maxFrames;
            size--;
            return true;
        }
    }

    @Override public double getDuration() { return duration; }
    @Override public boolean isError() { return error; }
    @Override public String getErrorMessage() { return errorMessage; }
    @Override public int getVideoWidth() { return width; }
    @Override public int getVideoHeight() { return height; }

    @Override
    public void close() {
        closed = true;
        started = false;
        seekGeneration.incrementAndGet();
        DecoderThread t;
        synchronized (this) {
            t = this.thread;
            this.thread = null;
        }
        if (t != null) {
            t.stopAndJoin(MediaConfig.DECODER_JOIN_TIMEOUT_MS);
        }
        synchronized (this) {
            size = 0;
            head = 0;
            tail = 0;
            freeBuffersIfSafeLocked();
        }
    }

    private void freeBuffersIfSafeLocked() {
        if (!closed || frameBuffers == null || activeReaders.get() > 0) return;
        for (int i = 0; i < frameBuffers.length; i++) {
            if (frameBuffers[i] != null) {
                PlatformBridge.cleanDirectBuffer(frameBuffers[i]);
                frameBuffers[i] = null;
            }
        }
        frameBuffers = null;
    }

    @Override
    public VideoFrame getNextFrame(long currentTimeMs) {
        double currentSec = currentTimeMs / 1000.0;
        boolean found = false;
        double framePts = 0.0;
        synchronized (this) {
            if (closed || size == 0) return null;
            while (size > 0) {
                if (ptsBuffer[head] <= currentSec) {
                    found = true;
                    if (size > 1 && ptsBuffer[(head + 1) % maxFrames] <= currentSec) {
                        head = (head + 1) % maxFrames;
                        size--;
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            }
            if (found) {
                framePts = ptsBuffer[head];
            }
        }
        if (found) {
            currentFrameObj.ready = true;
            currentFrameObj.pts = framePts;
            return currentFrameObj;
        }
        return null;
    }

    @Override
    public void seek(double timestampSec) {
        this.startSec = Math.max(0.0, timestampSec);
        final int gen = seekGeneration.incrementAndGet();
        final double target = this.startSec;
        SEEK_EXECUTOR.submit(() -> {
            while (!closed && seekGeneration.get() == gen) {
                DecoderThread old;
                synchronized (this) {
                    if (closed || seekGeneration.get() != gen) return;
                    old = this.thread;
                }
                if (old != null && old.isAlive()) {
                    old.stopAndJoin(MediaConfig.DECODER_JOIN_TIMEOUT_MS);
                    if (old.isAlive()) {
                        setError("Timed out stopping video decoder during seek");
                        return;
                    }
                }
                synchronized (this) {
                    if (closed || seekGeneration.get() != gen) return;
                    if (this.thread != old && this.thread != null && this.thread.isAlive()) {
                        continue;
                    }
                    this.head = 0;
                    this.tail = 0;
                    this.size = 0;
                    if (started && !closed) {
                        thread = new DecoderThread(target);
                        thread.setDaemon(true);
                        thread.start();
                    }
                    return;
                }
            }
        });
    }

    @Override
    public synchronized void start() {
        if (closed || localFile == null || frameBuffers == null) return;
        started = true;
        if (thread == null || !thread.isAlive()) {
            thread = new DecoderThread(startSec);
            thread.setDaemon(true);
            thread.start();
        }
    }

    @Override public void pause() {}

    protected void setError(String msg) {
        this.error = true;
        this.errorMessage = msg;
    }

    private final class DecoderThread extends Thread {
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final double seekOffset;
        private volatile Process process;

        DecoderThread(double seekOffset) {
            this.seekOffset = seekOffset;
            setName("UI-DirectVideoDecoder");
        }

        void stopAndJoin(long timeoutMs) {
            running.set(false);
            Process p = this.process;
            if (p != null) {
                FFmpegProcessHelper.destroyQuietly(p);
            }
            interrupt();
            if (isAlive() && Thread.currentThread() != this) {
                try {
                    join(timeoutMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (isAlive()) {
                    FFmpegProcessHelper.destroyQuietly(this.process);
                    try {
                        join(500L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }

        @Override
        public void run() {
            try {
                File ffmpeg = MediaManager.getFfmpegExecutable();
                if (ffmpeg == null || localFile == null || !running.get()) return;
                List<String> cmd = new ArrayList<>();
                cmd.add(ffmpeg.getAbsolutePath());
                cmd.add("-loglevel"); cmd.add("quiet");
                cmd.add("-protocol_whitelist"); cmd.add("file");
                cmd.add("-i"); cmd.add("file:" + localFile.getCanonicalPath());
                if (seekOffset > MediaConfig.FRAME_DROP_TOLERANCE_SEC) {
                    cmd.add("-ss");
                    cmd.add(String.format(Locale.US, "%.3f", seekOffset));
                }
                cmd.add("-i"); cmd.add("file:" + localFile.getCanonicalPath());
                cmd.add("-f"); cmd.add("rawvideo");
                cmd.add("-pix_fmt"); cmd.add("bgra");
                cmd.add("-s"); cmd.add(width + "x" + height);
                cmd.add("-an");
                cmd.add("-");
                Process p = new ProcessBuilder(cmd).redirectError(FFmpegProcessHelper.getNullDevice()).start();
                this.process = p;
                FFmpegProcessHelper.trackProcess(p);
                if (!running.get()) return;
                ReadableByteChannel channel = Channels.newChannel(p.getInputStream());
                int frameIndex = (int) Math.round(seekOffset * frameRate);
                while (running.get() && !closed) {
                    boolean full;
                    int currentTail;
                    ByteBuffer targetBuf;
                    synchronized (DirectMemoryVideoDecoder.this) {
                        if (closed || frameBuffers == null) break;
                        full = (size == maxFrames);
                        currentTail = tail;
                        targetBuf = !full ? frameBuffers[currentTail] : null;
                        if (targetBuf != null) {
                            activeReaders.incrementAndGet();
                        }
                    }
                    if (full) {
                        Thread.sleep(5);
                        continue;
                    }
                    if (targetBuf == null) break;
                    boolean completedFrame = false;
                    try {
                        targetBuf.clear();
                        while (targetBuf.hasRemaining() && running.get() && !closed) {
                            int r = channel.read(targetBuf);
                            if (r == -1) break;
                        }
                        if (running.get() && !closed && !targetBuf.hasRemaining()) {
                            targetBuf.flip();
                            synchronized (DirectMemoryVideoDecoder.this) {
                                if (!closed && frameBuffers != null) {
                                    ptsBuffer[currentTail] = frameIndex / frameRate;
                                    tail = (tail + 1) % maxFrames;
                                    size++;
                                    completedFrame = true;
                                }
                            }
                        }
                    } finally {
                        if (activeReaders.decrementAndGet() == 0 && closed) {
                            synchronized (DirectMemoryVideoDecoder.this) {
                                freeBuffersIfSafeLocked();
                            }
                        }
                    }
                    if (!completedFrame) break;
                    frameIndex++;
                }
            } catch (Exception e) {
                if (running.get() && !closed) {
                    if (X4UIMeta.getLogger() != null) {
                        X4UIMeta.getLogger().warn("[X4UI Video] FFmpeg process error: {}", e.getMessage());
                    }
                    String msg = (e.getMessage() != null && !e.getMessage().isEmpty()) ? e.getMessage() : e.getClass().getSimpleName();
                    setError("FFmpeg Process Error: " + msg);
                }
            } finally {
                Process p = this.process;
                FFmpegProcessHelper.destroyQuietly(p);
                FFmpegProcessHelper.untrackProcess(p);
            }
        }
    }
}
