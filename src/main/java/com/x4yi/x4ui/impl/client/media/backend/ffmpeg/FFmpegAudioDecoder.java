package com.x4yi.x4ui.impl.client.media.backend.ffmpeg;

import com.x4yi.x4ui.api.client.media.IAudioDecoder;
import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.media.MediaManager;
import com.x4yi.x4ui.impl.client.media.backend.OpenALAudioSink;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@SideOnly(Side.CLIENT)
public class FFmpegAudioDecoder implements IAudioDecoder {
    private static final ExecutorService SEEK_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "UI-AudioSeekWorker");
        t.setDaemon(true);
        return t;
    });

    private File localFile;
    private volatile OpenALAudioSink audioSink;
    private AudioDecoderThread thread;
    private double duration = -1;
    private volatile boolean error = false;
    private volatile String errorMessage = null;
    private volatile boolean closed = false;
    private volatile boolean started = false;
    private float volume = 1.0f;
    private boolean muted = false;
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
            if (probe.duration > 0.0) {
                this.duration = probe.duration;
            }
        } catch (Exception ignored) {
        }
        audioSink = new OpenALAudioSink();
        audioSink.init(MediaConfig.AUDIO_SAMPLE_RATE, MediaConfig.AUDIO_CHANNELS, MediaConfig.AUDIO_BITS_PER_SAMPLE);
        audioSink.setVolume(muted ? 0.0f : volume);
        thread = new AudioDecoderThread(startSec);
        thread.setDaemon(true);
    }

    @Override
    public void seek(double timestampSec) {
        this.startSec = Math.max(0.0, timestampSec);
        final int gen = seekGeneration.incrementAndGet();
        final double target = this.startSec;
        SEEK_EXECUTOR.submit(() -> {
            while (!closed && seekGeneration.get() == gen) {
                AudioDecoderThread old;
                synchronized (this) {
                    if (closed || seekGeneration.get() != gen) return;
                    old = this.thread;
                }
                if (old != null && old.isAlive()) {
                    old.stopAndJoin(MediaConfig.DECODER_JOIN_TIMEOUT_MS);
                    if (old.isAlive()) {
                        setError("Timed out stopping audio decoder during seek");
                        return;
                    }
                }
                synchronized (this) {
                    if (closed || seekGeneration.get() != gen) return;
                    if (this.thread != old && this.thread != null && this.thread.isAlive()) {
                        continue;
                    }
                    if (audioSink != null) {
                        audioSink.flush(target);
                    }
                    if (started && !closed) {
                        thread = new AudioDecoderThread(target);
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
        if (closed || localFile == null) return;
        started = true;
        if (thread == null || !thread.isAlive()) {
            thread = new AudioDecoderThread(startSec);
            thread.setDaemon(true);
            thread.start();
        }
        if (audioSink != null) {
            audioSink.start();
        }
    }

    @Override
    public synchronized void pause() {
        if (audioSink != null) {
            audioSink.pause();
        }
    }

    @Override
    public void close() {
        closed = true;
        started = false;
        seekGeneration.incrementAndGet();
        AudioDecoderThread t;
        OpenALAudioSink sink;
        synchronized (this) {
            t = this.thread;
            this.thread = null;
            sink = this.audioSink;
            this.audioSink = null;
        }
        if (t != null) {
            t.stopAndJoin(MediaConfig.DECODER_JOIN_TIMEOUT_MS);
        }
        if (sink != null) {
            sink.close();
        }
    }

    @Override
    public long getCurrentAudioTimeMs() {
        OpenALAudioSink sink = this.audioSink;
        return sink != null ? sink.getPlaybackTimeMs() : -1;
    }

    @Override
    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
        OpenALAudioSink sink = this.audioSink;
        if (sink != null) {
            sink.setVolume(muted ? 0.0f : this.volume);
        }
    }

    @Override public float getVolume() { return this.volume; }

    @Override
    public void setMuted(boolean muted) {
        this.muted = muted;
        OpenALAudioSink sink = this.audioSink;
        if (sink != null) {
            sink.setVolume(muted ? 0.0f : this.volume);
        }
    }

    @Override public boolean isMuted() { return this.muted; }
    @Override public double getDuration() { return duration; }
    @Override public boolean isError() { return error; }
    @Override public String getErrorMessage() { return errorMessage; }

    protected void setError(String msg) {
        this.error = true;
        this.errorMessage = msg;
    }

    private final class AudioDecoderThread extends Thread {
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final double seekOffset;
        private volatile Process process;

        AudioDecoderThread(double seekOffset) {
            this.seekOffset = seekOffset;
            setName("UI-FFmpegAudioDecoder");
        }

        void stopThread() {
            running.set(false);
            Process p = this.process;
            if (p != null) {
                FFmpegProcessHelper.destroyQuietly(p);
            }
            interrupt();
        }

        void stopAndJoin(long timeoutMs) {
            stopThread();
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
                cmd.add("-f"); cmd.add("s16le");
                cmd.add("-acodec"); cmd.add("pcm_s16le");
                cmd.add("-ac"); cmd.add(String.valueOf(MediaConfig.AUDIO_CHANNELS));
                cmd.add("-ar"); cmd.add(String.valueOf(MediaConfig.AUDIO_SAMPLE_RATE));
                cmd.add("-vn");
                cmd.add("-");
                Process p = new ProcessBuilder(cmd).redirectError(FFmpegProcessHelper.getNullDevice()).start();
                this.process = p;
                FFmpegProcessHelper.trackProcess(p);
                if (!running.get()) return;
                InputStream is = p.getInputStream();
                byte[] buffer = new byte[MediaConfig.AUDIO_BUFFER_BYTES];
                while (running.get()) {
                    int r = is.read(buffer, 0, buffer.length);
                    if (r == -1) break;
                    OpenALAudioSink sink = audioSink;
                    if (sink != null) {
                        sink.writePCM(buffer, 0, r);
                    }
                }
            } catch (Exception e) {
                if (running.get()) {
                    setError("FFmpeg Audio Process Error: " + e.getMessage());
                }
            } finally {
                Process p = this.process;
                FFmpegProcessHelper.destroyQuietly(p);
                FFmpegProcessHelper.untrackProcess(p);
            }
        }
    }
}
