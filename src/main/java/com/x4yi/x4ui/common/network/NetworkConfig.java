package com.x4yi.x4ui.common.network;

public final class NetworkConfig {
    private NetworkConfig() {}

    public static final int MAX_C2S_NBT_BYTES = 65536;
    public static final int MAX_S2C_NBT_BYTES = 262144;
    public static final int MAX_HANDSHAKE_VERSION_LENGTH = 64;
    public static final int MAX_ACTION_ID_LENGTH = 128;
    public static final int MAX_RPC_ID_LENGTH = 128;
    public static final int MAX_RPC_ERROR_CODE_LENGTH = 64;
    public static final int MAX_RPC_ERROR_MESSAGE_LENGTH = 512;
    public static final int MAX_STATE_KEY_LENGTH = 256;
    public static final int MAX_STATE_STRING_LENGTH = 16384;
    public static final int MAX_COMMAND_TYPE_LENGTH = 64;
    public static final int MAX_BATCH_ENTRIES = 1024;

    public static final long DEFAULT_ACTION_COOLDOWN_MS = 50L;
    public static final long UNSUBSCRIBE_COOLDOWN_MS = 50L;
    public static final int GLOBAL_BURST_CAPACITY = 40;
    public static final double GLOBAL_REFILL_PER_SECOND = 25.0;
    public static final int MAX_TRACKED_ACTIONS_PER_PLAYER = 128;
    public static final int MAX_RATE_LIMIT_PLAYERS = 4096;
    public static final long RATE_LIMIT_IDLE_EVICT_NANOS = 300_000_000_000L;
    public static final int RPC_SWEEP_INTERVAL_TICKS = 10;

    public static final long DEFAULT_RPC_TIMEOUT_MS = 5000L;
    public static final long MIN_RPC_TIMEOUT_MS = 100L;
    public static final long MAX_RPC_TIMEOUT_MS = 60000L;
    public static final int MAX_PENDING_RPCS = 256;

    public static final String ERR_NO_SERVER_SUPPORT = "NO_SERVER_SUPPORT";
    public static final String ERR_TIMEOUT = "TIMEOUT";
    public static final String ERR_CANCELLED = "CANCELLED";
    public static final String ERR_OVERFLOW = "TOO_MANY_PENDING_RPCS";
    public static final String ERR_RATE_LIMITED = "RATE_LIMITED";
    public static final String ERR_UNKNOWN_RPC = "UNKNOWN_RPC";
    public static final String ERR_FORBIDDEN = "FORBIDDEN";
    public static final String ERR_INTERNAL = "INTERNAL_ERROR";

    public static final int MAX_DOWNLOAD_BYTES = 100 * 1024 * 1024;
    public static final int MAX_IMAGE_DOWNLOAD_BYTES = 16 * 1024 * 1024;
    public static final int MAX_HTTP_REDIRECTS = 5;
    public static final int HTTP_CONNECT_TIMEOUT_MS = 10000;
    public static final int HTTP_READ_TIMEOUT_MS = 20000;
    public static final String HTTP_USER_AGENT = "Mozilla/5.0 (compatible; X4UI/r1.0b8)";
    public static final String PROP_ALLOW_LOCAL_MEDIA = "x4ui.allowLocalMedia";
}
