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
    private Runnable progressUnbinder = null;
    private Direction direction = Direction.LEFT_TO_RIGHT;
    private int backgroundColor = 0xFF2B2B2B;
    private int fillColor = 0xFF4CAF50;
    private ResourceLocation texture = null;
    private float texU = 0.0f;
    private float texV = 0.0f;
    private float texUWidth = 0.0f;
    private float texVHeight = 0.0f;
    private int texWidth = 256;
    private int texHeight = 256;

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
    }

    public float getProgress() { return progress; }
    public GuiProgressBar withDirection(Direction direction) { this.direction = direction != null ? direction : Direction.LEFT_TO_RIGHT; return this; }
    public GuiProgressBar withColors(int backgroundColor, int fillColor) { this.backgroundColor = backgroundColor; this.fillColor = fillColor; return this; }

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

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (width <= 0 || height <= 0) return;
        int ax = getAbsoluteX();
        int ay = getAbsoluteY();
        if (texture == null && backgroundColor != 0) {
            gfx.drawRect(ax, ay, width, height, backgroundColor);
        }
        if (progress <= 0.0f) return;
        int fillW = Math.round(width * progress);
        int fillH = Math.round(height * progress);
        if (texture != null) {
            switch (direction) {
                case LEFT_TO_RIGHT:
                    if (fillW > 0) gfx.drawTextureRegion(texture, ax, ay, fillW, height, texU, texV, texUWidth * progress, texVHeight, texWidth, texHeight);
                    break;
                case RIGHT_TO_LEFT:
                    if (fillW > 0) gfx.drawTextureRegion(texture, ax + width - fillW, ay, fillW, height, texU + texUWidth * (1.0f - progress), texV, texUWidth * progress, texVHeight, texWidth, texHeight);
                    break;
                case BOTTOM_TO_TOP:
                    if (fillH > 0) gfx.drawTextureRegion(texture, ax, ay + height - fillH, width, fillH, texU, texV + texVHeight * (1.0f - progress), texUWidth, texVHeight * progress, texWidth, texHeight);
                    break;
                case TOP_TO_BOTTOM:
                    if (fillH > 0) gfx.drawTextureRegion(texture, ax, ay, width, fillH, texU, texV, texUWidth, texVHeight * progress, texWidth, texHeight);
                    break;
            }
            return;
        }
        switch (direction) {
            case LEFT_TO_RIGHT:
                if (fillW > 0) gfx.drawRect(ax, ay, fillW, height, fillColor);
                break;
            case RIGHT_TO_LEFT:
                if (fillW > 0) gfx.drawRect(ax + width - fillW, ay, fillW, height, fillColor);
                break;
            case BOTTOM_TO_TOP:
                if (fillH > 0) gfx.drawRect(ax, ay + height - fillH, width, fillH, fillColor);
                break;
            case TOP_TO_BOTTOM:
                if (fillH > 0) gfx.drawRect(ax, ay, width, fillH, fillColor);
                break;
        }
    }
}
