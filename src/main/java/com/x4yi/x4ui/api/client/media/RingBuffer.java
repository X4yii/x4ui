package com.x4yi.x4ui.api.client.media;

public class RingBuffer {
    private final VideoFrame[] buffer;
    private int head = 0;
    private int tail = 0;
    private int size = 0;
    private int generation = 0;
    private final int capacity;

    public RingBuffer(int capacity, int width, int height) {
        this.capacity = Math.max(1, capacity);
        this.buffer = new VideoFrame[this.capacity];
        for (int i = 0; i < this.capacity; i++) {
            buffer[i] = new VideoFrame(width, height);
        }
    }

    public synchronized int getGeneration() {
        return generation;
    }

    public synchronized boolean isFull() {
        return size == capacity;
    }

    public synchronized boolean isEmpty() {
        return size == 0;
    }

    public synchronized VideoFrame getTail() {
        return size < capacity ? buffer[tail] : null;
    }

    public synchronized void pushTail() {
        pushTail(this.generation);
    }

    public synchronized boolean pushTail(int expectedGeneration) {
        if (expectedGeneration != this.generation || size >= capacity) {
            return false;
        }
        tail = (tail + 1) % capacity;
        size++;
        return true;
    }

    public synchronized VideoFrame getHead() {
        return size > 0 ? buffer[head] : null;
    }

    public synchronized VideoFrame peekReadyForTime(double currentSec) {
        if (size == 0) return null;
        while (size > 0) {
            VideoFrame f = buffer[head];
            if (!f.ready) {
                popHead();
                continue;
            }
            if (f.pts <= currentSec) {
                if (size > 1) {
                    VideoFrame next = buffer[(head + 1) % capacity];
                    if (next.ready && next.pts <= currentSec) {
                        popHead();
                        continue;
                    }
                }
                return f;
            }
            return null;
        }
        return null;
    }

    public synchronized void popHead() {
        if (size > 0) {
            buffer[head].ready = false;
            head = (head + 1) % capacity;
            size--;
        }
    }

    public synchronized void clear() {
        generation++;
        head = 0;
        tail = 0;
        size = 0;
        for (VideoFrame f : buffer) {
            f.ready = false;
        }
    }
}
