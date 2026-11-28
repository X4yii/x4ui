package com.x4yi.x4ui.impl.client.media;

import com.x4yi.x4ui.api.client.media.IAudioDecoder;
import com.x4yi.x4ui.api.client.media.IVideoDecoder;

public class MediaPlayer {
    private volatile IVideoDecoder videoDecoder;
    private volatile IAudioDecoder audioDecoder;
    private volatile boolean playing = false;
    private volatile long playStartNanos = -1L;
    private volatile double pausedTimeSec = 0.0;

    public void setVideoDecoder(IVideoDecoder decoder) {
        this.videoDecoder = decoder;
    }

    public void setAudioDecoder(IAudioDecoder decoder) {
        this.audioDecoder = decoder;
    }

    public void play() {
        if (!playing) {
            playing = true;
            playStartNanos = System.nanoTime() - (long) (pausedTimeSec * 1_000_000_000.0);
            if (videoDecoder != null) videoDecoder.start();
            if (audioDecoder != null) audioDecoder.start();
        }
    }

    public void pause() {
        if (playing) {
            playing = false;
            pausedTimeSec = getPlaybackTimeSec();
            if (videoDecoder != null) videoDecoder.pause();
            if (audioDecoder != null) audioDecoder.pause();
        }
    }

    public void stop() {
        playing = false;
        playStartNanos = -1L;
        pausedTimeSec = 0.0;
        IVideoDecoder vd = this.videoDecoder;
        IAudioDecoder ad = this.audioDecoder;
        this.videoDecoder = null;
        this.audioDecoder = null;
        if (vd != null) vd.close();
        if (ad != null) ad.close();
    }

    public double getPlaybackTimeSec() {
        if (!playing) return pausedTimeSec;
        if (audioDecoder != null) {
            long audioTimeMs = audioDecoder.getCurrentAudioTimeMs();
            if (audioTimeMs >= 0) {
                return audioTimeMs / 1000.0;
            }
        }
        return Math.max(0.0, (System.nanoTime() - playStartNanos) / 1_000_000_000.0);
    }

    public IVideoDecoder getVideoDecoder() {
        return videoDecoder;
    }

    public IAudioDecoder getAudioDecoder() {
        return audioDecoder;
    }

    public void seek(double timestampSec) {
        timestampSec = Math.max(0.0, timestampSec);
        double dur = getDuration();
        if (dur > 0) {
            timestampSec = Math.min(dur, timestampSec);
        }
        pausedTimeSec = timestampSec;
        playStartNanos = System.nanoTime() - (long) (timestampSec * 1_000_000_000.0);
        if (videoDecoder != null) {
            videoDecoder.seek(timestampSec);
        }
        if (audioDecoder != null) {
            audioDecoder.seek(timestampSec);
        }
    }

    public double getDuration() {
        if (videoDecoder != null && videoDecoder.getDuration() > 0) {
            return videoDecoder.getDuration();
        }
        if (audioDecoder != null && audioDecoder.getDuration() > 0) {
            return audioDecoder.getDuration();
        }
        return -1;
    }

    public boolean isPlaying() {
        return playing;
    }
}
