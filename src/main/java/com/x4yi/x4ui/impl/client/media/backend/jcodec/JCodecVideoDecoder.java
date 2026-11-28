package com.x4yi.x4ui.impl.client.media.backend.jcodec;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.api.client.media.IVideoDecoder;
import com.x4yi.x4ui.api.client.media.RingBuffer;
import com.x4yi.x4ui.api.client.media.VideoFrame;
import com.x4yi.x4ui.impl.client.media.MediaConfig;
import com.x4yi.x4ui.impl.client.media.backend.ffmpeg.FFmpegProcessHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jcodec.codecs.h264.H264Decoder;
import org.jcodec.codecs.h264.H264Utils;
import org.jcodec.codecs.h264.mp4.AvcCBox;
import org.jcodec.common.DemuxerTrack;
import org.jcodec.common.DemuxerTrackMeta;
import org.jcodec.common.io.FileChannelWrapper;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Packet;
import org.jcodec.common.model.Picture;
import org.jcodec.containers.mp4.boxes.Box;
import org.jcodec.containers.mp4.boxes.SampleEntry;
import org.jcodec.containers.mp4.demuxer.AbstractMP4DemuxerTrack;
import org.jcodec.containers.mp4.demuxer.MP4Demuxer;

import java.io.File;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@SideOnly(Side.CLIENT)
public class JCodecVideoDecoder implements IVideoDecoder {
    private File localFile;
    private int width;
    private int height;
    private double duration = -1;
    private RingBuffer ringBuffer;
    private DecoderThread thread;
    private volatile boolean error = false;
    private volatile String errorMessage = null;
    private volatile double pendingSeekSec = -1.0;

    @Override
    public void init(String url) throws Exception {
        File file = FFmpegProcessHelper.verifyCacheLocalFile(url);
        this.localFile = file;
        FileChannelWrapper ch = null;
        try {
            ch = NIOUtils.readableChannel(file);
            MP4Demuxer demuxer = MP4Demuxer.createRawMP4Demuxer(ch);
            DemuxerTrack rawVideoTrack = demuxer.getVideoTrack();
            if (rawVideoTrack == null) {
                setError("No video track found");
                return;
            }
            DemuxerTrackMeta meta = rawVideoTrack.getMeta();
            if (meta == null || meta.getVideoCodecMeta() == null || meta.getVideoCodecMeta().getSize() == null) {
                setError("Cannot read video metadata");
                return;
            }
            this.width = meta.getVideoCodecMeta().getSize().getWidth();
            this.height = meta.getVideoCodecMeta().getSize().getHeight();
            this.duration = meta.getTotalDuration();
            if (width <= 0 || height <= 0
                    || width > MediaConfig.MAX_VIDEO_WIDTH
                    || height > MediaConfig.MAX_VIDEO_HEIGHT
                    || ((long) width * (long) height) > MediaConfig.MAX_VIDEO_PIXELS) {
                setError("Video dimensions exceed allowed limits: " + width + "x" + height);
                return;
            }
            ringBuffer = new RingBuffer(MediaConfig.JCODEC_RING_BUFFER_SIZE, width, height);
            thread = new DecoderThread(file, ringBuffer, this);
            thread.setDaemon(true);
        } catch (Exception e) {
            setError("Init Error: " + e.getMessage());
            throw e;
        } finally {
            NIOUtils.closeQuietly(ch);
        }
    }

    @Override public double getDuration() { return duration; }
    @Override public boolean isError() { return error; }
    @Override public String getErrorMessage() { return errorMessage; }
    @Override public int getVideoWidth() { return width; }
    @Override public int getVideoHeight() { return height; }

    @Override
    public void close() {
        DecoderThread t = this.thread;
        this.thread = null;
        if (t != null) {
            t.stopAndJoin(MediaConfig.DECODER_JOIN_TIMEOUT_MS);
        }
        if (ringBuffer != null) {
            ringBuffer.clear();
            ringBuffer = null;
        }
    }

    @Override
    public VideoFrame getNextFrame(long currentTimeMs) {
        if (ringBuffer == null) return null;
        return ringBuffer.peekReadyForTime(currentTimeMs / 1000.0);
    }

    public void popFrame() {
        if (ringBuffer != null) {
            ringBuffer.popHead();
        }
    }

    @Override
    public void start() {
        if (thread == null || thread.getState() == Thread.State.TERMINATED) {
            if (localFile != null && ringBuffer != null) {
                thread = new DecoderThread(localFile, ringBuffer, this);
                thread.setDaemon(true);
                thread.start();
            }
        } else if (!thread.isAlive()) {
            thread.start();
        }
    }

    @Override public void pause() {}

    @Override
    public void seek(double timestampSec) {
        this.pendingSeekSec = Math.max(0.0, timestampSec);
        if (ringBuffer != null) {
            ringBuffer.clear();
        }
    }

    protected void setError(String msg) {
        this.error = true;
        this.errorMessage = msg;
    }

    private static final class DecoderThread extends Thread {
        private final File videoFile;
        private final RingBuffer buffer;
        private final JCodecVideoDecoder parent;
        private final AtomicBoolean running = new AtomicBoolean(true);

        DecoderThread(File videoFile, RingBuffer buffer, JCodecVideoDecoder parent) {
            this.videoFile = videoFile;
            this.buffer = buffer;
            this.parent = parent;
            setName("UI-JCodecDecoder-" + videoFile.getName());
        }

        void stopAndJoin(long timeoutMs) {
            running.set(false);
            interrupt();
            if (isAlive() && Thread.currentThread() != this) {
                try {
                    join(timeoutMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        @Override
        public void run() {
            FileChannelWrapper ch = null;
            try {
                ch = NIOUtils.readableChannel(videoFile);
                MP4Demuxer demuxer = MP4Demuxer.createRawMP4Demuxer(ch);
                AbstractMP4DemuxerTrack videoTrack = (AbstractMP4DemuxerTrack) demuxer.getVideoTrack();
                DemuxerTrackMeta meta = videoTrack.getMeta();
                int frameTotal = meta.getTotalFrames();
                double duration = meta.getTotalDuration();
                double frameRate = (frameTotal > 0 && duration > 0) ? (double) frameTotal / duration : MediaConfig.DEFAULT_FRAME_RATE;
                SampleEntry[] sampleEntries = videoTrack.getSampleEntries();
                AvcCBox avcC = null;
                for (Box b : sampleEntries[0].getBoxes()) {
                    if (b instanceof AvcCBox) {
                        avcC = (AvcCBox) b;
                        break;
                    }
                }
                if (avcC == null) {
                    parent.setError("No AvcC (H.264 header) in video");
                    return;
                }
                H264Decoder decoder = new H264Decoder();
                decoder.addSps(avcC.getSpsList());
                decoder.addPps(avcC.getPpsList());
                int w = parent.width;
                int h = parent.height;
                int planeBytes = w * h * 2;
                byte[][] decodeBuffer = new byte[][] { new byte[planeBytes], new byte[planeBytes], new byte[planeBytes] };
                int frameIndex = 0;
                while (running.get()) {
                    double targetSeek = parent.pendingSeekSec;
                    if (targetSeek >= 0.0) {
                        parent.pendingSeekSec = -1.0;
                        int targetFrame = (int) Math.max(0, Math.min(Math.max(0, frameTotal - 1), Math.round(targetSeek * frameRate)));
                        try {
                            videoTrack.gotoFrame(targetFrame);
                            frameIndex = targetFrame;
                            buffer.clear();
                        } catch (Exception ignored) {
                        }
                    }
                    if (buffer.isFull()) {
                        Thread.sleep(MediaConfig.JCODEC_IDLE_SLEEP_MS);
                        continue;
                    }
                    int gen = buffer.getGeneration();
                    VideoFrame frame = buffer.getTail();
                    if (frame != null && !frame.ready) {
                        Packet pkt = videoTrack.nextFrame();
                        if (pkt == null) {
                            break;
                        }
                        List<ByteBuffer> nals = H264Utils.splitMOVPacket(pkt.getData(), avcC);
                        Picture pic = decoder.decodeFrameFromNals(nals, decodeBuffer);
                        if (pic == null) {
                            continue;
                        }
                        if (buffer.getGeneration() != gen) {
                            continue;
                        }
                        convertYUV420ToARGB(pic, frame.pixels, w, h);
                        frame.pts = frameIndex / frameRate;
                        frame.ready = true;
                        buffer.pushTail(gen);
                        frameIndex++;
                    }
                }
            } catch (Throwable e) {
                if (running.get()) {
                    parent.setError("Decoder Error: " + e.getMessage());
                    if (X4UIMeta.getLogger() != null) {
                        X4UIMeta.getLogger().warn("[X4UI Video] JCodec decoder error: {}", e.getMessage());
                    }
                }
            } finally {
                NIOUtils.closeQuietly(ch);
            }
        }

        private void convertYUV420ToARGB(Picture pic, int[] dest, int w, int h) {
            byte[] y = pic.getPlaneData(0);
            byte[] u = pic.getPlaneData(1);
            byte[] v = pic.getPlaneData(2);
            int uvStride = pic.getPlaneWidth(1);
            int maxPixels = Math.min(dest.length, w * h);
            for (int j = 0; j < h; j++) {
                int yRow = j * w;
                int uvRow = (j >> 1) * uvStride;
                for (int i = 0; i < w; i++) {
                    int pixelIdx = yRow + i;
                    if (pixelIdx >= maxPixels) break;
                    int yVal = y[pixelIdx] & 0xFF;
                    int uVal = (u[uvRow + (i >> 1)] & 0xFF) - 128;
                    int vVal = (v[uvRow + (i >> 1)] & 0xFF) - 128;
                    int r = yVal + ((359 * vVal) >> 8);
                    int g = yVal - ((88 * uVal + 183 * vVal) >> 8);
                    int b = yVal + ((454 * uVal) >> 8);
                    if (r < 0) r = 0; else if (r > 255) r = 255;
                    if (g < 0) g = 0; else if (g > 255) g = 255;
                    if (b < 0) b = 0; else if (b > 255) b = 255;
                    dest[pixelIdx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
        }
    }
}
