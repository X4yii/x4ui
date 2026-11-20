package com.x4yi.x4ui.client.gui.utils;

public final class UIConstants {
    private UIConstants() {}

    public static final float DEFAULT_DELTA_TIME = 0.016f;
    public static final float MAX_DELTA_TIME = 0.1f;
    public static final float OPEN_ANIMATION_SPEED = 8.0f;
    public static final float OPEN_ANIMATION_START_SCALE = 0.9f;
    public static final float OPEN_ANIMATION_SCALE_DELTA = 0.1f;
    public static final float HOVER_LERP_SPEED = 10.0f;
    public static final float BUTTON_HOVER_BRIGHTEN = 0.14f;

    public static final int DEFAULT_DIM_COLOR = 0xB0080A10;
    public static final int WINDOW_ROOT_PADDING = 16;
    public static final int WINDOW_MIN_WIDTH = 200;
    public static final int WINDOW_MIN_HEIGHT = 140;
    public static final int WINDOW_MARGIN = 32;
    public static final int WINDOW_CARD_PADDING = 12;
    public static final int WINDOW_CARD_GAP = 8;

    public static final int TOOLTIP_OFFSET_X = 12;
    public static final int TOOLTIP_OFFSET_Y = 12;
    public static final int TOOLTIP_FLIP_MARGIN = 28;
    public static final int TOOLTIP_MIN_X = 2;
    public static final int TOOLTIP_BOTTOM_MARGIN = 6;

    public static final int DEFAULT_BUTTON_WIDTH = 100;
    public static final int DEFAULT_BUTTON_HEIGHT = 20;
    public static final int DEFAULT_SLOT_SIZE = 18;
    public static final int HIDDEN_SLOT_COORD = -9999;
    public static final int TEXT_INPUT_PADDING_X = 4;
    public static final int TEXT_INPUT_INNER_MARGIN = 8;

    public static final int SCROLLBAR_WIDTH = 6;
    public static final int SCROLLBAR_MIN_THUMB = 20;
    public static final int SCROLL_STEP_PX = 22;
    public static final float SCROLL_SMOOTH_SPEED = 0.2f;

    public static final int DEFAULT_CONTAINER_WIDTH = 176;
    public static final int DEFAULT_CONTAINER_HEIGHT = 166;
    public static final int SIDE_PANEL_GAP = 8;

    public static final int DEFAULT_TOAST_WIDTH = 220;
    public static final int DEFAULT_TOAST_HEIGHT = 44;
    public static final float DEFAULT_TOAST_DURATION = 4.0f;
    public static final float MIN_TOAST_DURATION = 0.5f;
    public static final float MAX_TOAST_DURATION = 30.0f;
    public static final int TOAST_PADDING = 8;
    public static final int TOAST_GAP = 2;
    public static final int TOAST_BORDER_RADIUS = 6;

    public static final int CARD_BORDER_RADIUS = 6;
    public static final int CARD_BORDER_WIDTH = 1;

    public static final long PRELOAD_WAIT_TIMEOUT_MS = 35000L;
    public static final long PRELOAD_POLL_INTERVAL_MS = 50L;
    public static final long PRELOAD_STALL_INTERVAL_MS = 100L;
    public static final int PRELOAD_MAX_WAIT_SECONDS = 10;
    public static final int NINESLICE_HIGHRES_THRESHOLD = 128;
    public static final int MAX_SPRITE_CATCHUP_STEPS = 5;
}
