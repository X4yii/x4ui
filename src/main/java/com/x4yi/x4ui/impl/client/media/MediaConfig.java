package com.x4yi.x4ui.impl.client.media;

public final class MediaConfig {
    private MediaConfig() {}

    public static final int MAX_VIDEO_WIDTH = 1280;
    public static final int MAX_VIDEO_HEIGHT = 720;
    public static final long MAX_VIDEO_PIXELS = (long) MAX_VIDEO_WIDTH * MAX_VIDEO_HEIGHT;
    public static final int DIRECT_FRAME_BUFFER_COUNT = 16;
    public static final int JCODEC_RING_BUFFER_SIZE = 6;
    public static final double DEFAULT_FRAME_RATE = 30.0;
    public static final double MIN_FRAME_RATE = 1.0;
    public static final double MAX_FRAME_RATE = 120.0;
    public static final double FRAME_DROP_TOLERANCE_SEC = 0.05;

    public static final int AUDIO_SAMPLE_RATE = 48000;
    public static final int AUDIO_CHANNELS = 2;
    public static final int AUDIO_BITS_PER_SAMPLE = 16;
    public static final int AUDIO_BUFFER_BYTES = 8192;
    public static final int AUDIO_POOL_BUFFERS = 8;

    public static final int FFMPEG_PROBE_TIMEOUT_SEC = 15;
    public static final int FFMPEG_VERSION_TIMEOUT_SEC = 5;
    public static final int FFMPEG_TRANSCODE_TIMEOUT_SEC = 120;
    public static final long DECODER_JOIN_TIMEOUT_MS = 1500L;
    public static final long JCODEC_IDLE_SLEEP_MS = 8L;
    public static final int FFMPEG_CRF = 23;
    public static final String FFMPEG_AUDIO_BITRATE = "128k";
    public static final int STREAM_COPY_BUFFER_BYTES = 16384;
    public static final long MILLIS_PER_DAY = 86400000L;
    public static final long MIN_EXECUTABLE_BYTES = 1024L;

    public static final int MAX_IMAGE_WIDTH = 4096;
    public static final int MAX_IMAGE_HEIGHT = 4096;
    public static final long MAX_IMAGE_PIXELS = (long) MAX_IMAGE_WIDTH * MAX_IMAGE_HEIGHT;
    public static final int MAX_CACHED_REMOTE_TEXTURES = 64;

    public static final String DEFAULT_MOD_ID = "global";
    public static final String CACHE_DIR_RELATIVE = "x4ui/cache";
    public static final String IMAGE_CACHE_DIR_RELATIVE = "x4ui/cache/images";
    public static final String BIN_DIR_RELATIVE = "x4ui/bin";
    public static final String PROP_FFMPEG_PATH = "x4ui.ffmpeg.path";
    public static final String ENV_FFMPEG_PATH = "X4UI_FFMPEG";

    public static final int MAX_SPRITE_CATCHUP_STEPS = 8;
    public static final int NINESLICE_HIGHRES_THRESHOLD = 256;
}
