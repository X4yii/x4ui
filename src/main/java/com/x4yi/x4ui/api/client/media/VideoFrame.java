package com.x4yi.x4ui.api.client.media;

public class VideoFrame {
    public int[] pixels;
    public double pts;
    public volatile boolean ready = false;

    public VideoFrame() {
        this.pixels = null;
    }

    public VideoFrame(int width, int height) {
        this.pixels = new int[width * height];
    }
}
