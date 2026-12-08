package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.common.State;
import net.minecraft.util.ResourceLocation;

public class GuiProgressBar extends GuiComponent {
    public enum Direction {
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT,
        BOTTOM_TO_TOP,
        TOP_TO_BOTTOM
    }

    private float progress = 0.0f;
    private float displayedProgress = 0.0f;
    private float smoothSpeed = 0.0f;
    private float minValue = 0.0f;
    private float maxValue = 1.0f;
    private Runnable progressUnbinder = null;
    private Direction direction = Direction.LEFT_TO_RIGHT;
    private int backgroundColor = 0;
    private int fillColor = 0;
    private ResourceLocation texture = null;
    private float texU = 0.0f;
    private float texV = 0.0f;
    private float texUWidth = 0.0f;
    private float texVHeight = 0.0f;
    private int texWidth = 256;
    private int texHeight = 256;
    private ResourceLocation bgTexture = null;
    private float bgTexU = 0.0f;
    private float bgTexV = 0.0f;
    private float bgTexUWidth = 0.0f;
    private float bgTexVHeight = 0.0f;
    private int bgTexWidth = 256;
    private int bgTexHeight = 256;
    private String overlayText = null;
    private boolean showPercent = false;

    public GuiProgressBar(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public static GuiProgressBar of(int width, int height, State<Float> state) {
        GuiProgressBar bar = new GuiProgressBar(0, 0, width, height);
        bar.bindProgress(state);
        return bar;
    }

    public GuiProgressBar bindProgress(State<Float> state) {
        if (progressUnbinder != null) {
            progressUnbinder.run();
            progressUnbinder = null;
        }
        if (state != null) {
            java.util.function.Consumer<Float> listener = val -> {
                if (isDestroyed()) return;
                net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getMinecraft();
                Runnable apply = () -> {
                    if (!isDestroyed()) setProgress(val != null ? val : 0.0f);
                };
                if (client == null || client.isCallingFromMinecraftThread()) {
                    apply.run();
                } else {
                    client.addScheduledTask(apply);
                }
            };
            Runnable unbind = state.addListenerWithUnbinder(listener);
            progressUnbinder = unbind;
            addUnbinder(() -> {
                if (progressUnbinder == unbind) {
                    unbind.run();
                    progressUnbinder = null;
                }
            });
            listener.accept(state.get());
        }
        return this;
    }

    public void setProgress(float progress) {
        float clamped = Float.isFinite(progress) ? Math.max(0.0f, Math.min(1.0f, progress)) : 0.0f;
        this.progress = clamped;
        if (this.smoothSpeed <= 0.0f) {
            this.displayedProgress = clamped;
        }
    }

    public void setValue(float value) {
        float span = maxValue - minValue;
        if (!Float.isFinite(value) || !Float.isFinite(span) || span <= 0.0f) {
            setProgress(0.0f);
            return;
        }
        setProgress((value - minValue) / span);
    }

    public float getProgress() { return progress; }
    public float getDisplayedProgress() { return displayedProgress; }
    public GuiProgressBar withRange(float min, float max) {
        if (Float.isFinite(min) && Float.isFinite(max) && max > min) {
            this.minValue = min;
            this.maxValue = max;
        }
        return this;
    }
    public GuiProgressBar withSmoothSpeed(float unitsPerSecond) {
        this.smoothSpeed = Float.isFinite(unitsPerSecond) ? Math.max(0.0f, unitsPerSecond) : 0.0f;
        if (this.smoothSpeed <= 0.0f) this.displayedProgress = this.progress;
        return this;
    }
    public GuiProgressBar withDirection(Direction direction) { this.direction = direction != null ? direction : Direction.LEFT_TO_RIGHT; return this; }
    public GuiProgressBar withColors(int backgroundColor, int fillColor) { this.backgroundColor = backgroundColor; this.fillColor = fillColor; return this; }
    public GuiProgressBar withOverlayText(String text) { this.overlayText = text; return this; }
    public GuiProgressBar withShowPercent(boolean showPercent) { this.showPercent = showPercent; return this; }

    public GuiProgressBar withTexture(ResourceLocation texture, float u, float v, float uWidth, float vHeight, int texWidth, int texHeight) {
        this.texture = texture;
        this.texU = u;
        this.texV = v;
        this.texUWidth = uWidth;
        this.texVHeight = vHeight;
        this.texWidth = Math.max(1, texWidth);
        this.texHeight = Math.max(1, texHeight);
        return this;
    }

    public GuiProgressBar withBackgroundTexture(ResourceLocation texture, float u, float v, float uWidth, float vHeight, int texWidth, int texHeight) {
        this.bgTexture = texture;
        this.bgTexU = u;
        this.bgTexV = v;
        this.bgTexUWidth = uWidth;
        this.bgTexVHeight = vHeight;
        this.bgTexWidth = Math.max(1, texWidth);
        this.bgTexHeight = Math.max(1, texHeight);
        return this;
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (smoothSpeed > 0.0f && deltaTime > 0.0f && displayedProgress != progress) {
            float step = smoothSpeed * deltaTime;
            if (displayedProgress < progress) {
                displayedProgress = Math.min(progress, displayedProgress + step);
            } else {
                displayedProgress = Math.max(progress, displayedProgress - step);
            }
        }
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (width <= 0 || height <= 0) return;
        int ax = getAbsoluteX();
        int ay = getAbsoluteY();
        float p = smoothSpeed > 0.0f ? displayedProgress : progress;
        if (bgTexture != null) {
            gfx.drawTextureRegion(bgTexture, ax, ay, width, height, bgTexU, bgTexV, bgTexUWidth, bgTexVHeight, bgTexWidth, bgTexHeight);
        }
        if (texture != null) {
            if (bgTexture == null && backgroundColor != 0) {
                gfx.drawRect(ax, ay, width, height, backgroundColor);
            }
            if (p > 0.0f) {
                int fillW = Math.round(width * p);
                int fillH = Math.round(height * p);
                switch (direction) {
                    case LEFT_TO_RIGHT:
                        if (fillW > 0) gfx.drawTextureRegion(texture, ax, ay, fillW, height, texU, texV, texUWidth * p, texVHeight, texWidth, texHeight);
                        break;
                    case RIGHT_TO_LEFT:
                        if (fillW > 0) gfx.drawTextureRegion(texture, ax + width - fillW, ay, fillW, height, texU + texUWidth * (1.0f - p), texV, texUWidth * p, texVHeight, texWidth, texHeight);
                        break;
                    case BOTTOM_TO_TOP:
                        if (fillH > 0) gfx.drawTextureRegion(texture, ax, ay + height - fillH, width, fillH, texU, texV + texVHeight * (1.0f - p), texUWidth, texVHeight * p, texWidth, texHeight);
                        break;
                    case TOP_TO_BOTTOM:
                        if (fillH > 0) gfx.drawTextureRegion(texture, ax, ay, width, fillH, texU, texV, texUWidth, texVHeight * p, texWidth, texHeight);
                        break;
                }
            }
        } else {
            getTheme().drawProgressBar(gfx, ax, ay, width, height, p, direction, backgroundColor, fillColor);
        }
        String label = overlayText != null ? overlayText : (showPercent ? (Math.round(p * 100.0f) + "%") : null);
        if (label != null && !label.isEmpty()) {
            gfx.drawStringCentered(label, ax + width / 2.0f, ay + (height - gfx.getFontHeight()) / 2.0f, 0xFFFFFFFF, true);
        }
    }
}
