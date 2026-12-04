package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;

public class GuiButton extends GuiComponent {
    public enum Variant {
        DEFAULT, PRIMARY, SECONDARY, SUCCESS, DANGER, GHOST
    }

    protected String text;
    protected Runnable onClick;
    protected float hoverLerp = 0.0f;
    protected Variant variant = Variant.DEFAULT;
    protected boolean selected = false;
    protected float lastDeltaTime = UIConstants.DEFAULT_DELTA_TIME;
    protected ResourceLocation iconTexture = null;
    protected float iconU = 0.0f;
    protected float iconV = 0.0f;
    protected int iconWidth = 0;
    protected int iconHeight = 0;
    protected int iconTexWidth = 256;
    protected int iconTexHeight = 256;

    public GuiButton(int x, int y, int width, int height, String text, Runnable onClick) {
        super(x, y, width, height);
        this.text = text;
        this.onClick = onClick;
    }

    public static GuiButton of(String text, Runnable onClick) {
        return new GuiButton(0, 0, UIConstants.DEFAULT_BUTTON_WIDTH, UIConstants.DEFAULT_BUTTON_HEIGHT, text, onClick);
    }

    public static GuiButton of(int width, int height, String text, Runnable onClick) {
        return new GuiButton(0, 0, width, height, text, onClick);
    }

    public GuiButton withVariant(Variant variant) { this.variant = variant != null ? variant : Variant.DEFAULT; return this; }
    public GuiButton withSelected(boolean selected) { this.selected = selected; return this; }
    public GuiButton withIcon(ResourceLocation texture, float u, float v, int iconW, int iconH, int texW, int texH) {
        this.iconTexture = texture;
        this.iconU = u;
        this.iconV = v;
        this.iconWidth = Math.max(0, iconW);
        this.iconHeight = Math.max(0, iconH);
        this.iconTexWidth = Math.max(1, texW);
        this.iconTexHeight = Math.max(1, texH);
        return this;
    }
    public void setSelected(boolean selected) { this.selected = selected; }
    public boolean isSelected() { return selected; }

    @Override public GuiButton withPercentWidth(float percentWidth) { super.withPercentWidth(percentWidth); return this; }
    @Override public GuiButton withPercentHeight(float percentHeight) { super.withPercentHeight(percentHeight); return this; }
    @Override public GuiButton withSize(int width, int height) { super.withSize(width, height); return this; }
    @Override public GuiButton withTooltip(String tooltipText) { super.withTooltip(tooltipText); return this; }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (deltaTime > 0.0f) {
            this.lastDeltaTime = deltaTime;
        }
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        boolean hovered = isMouseOver(mouseX, mouseY) && enabled;
        float dt = lastDeltaTime > 0.0f ? lastDeltaTime : UIConstants.DEFAULT_DELTA_TIME;
        float speed = Math.min(1.0f, UIConstants.HOVER_LERP_SPEED * dt);
        hoverLerp = hovered ? Math.min(1.0f, hoverLerp + speed) : Math.max(0.0f, hoverLerp - speed);
        getTheme().drawButton(gfx, getAbsoluteX(), getAbsoluteY(), width, height, text, variant, enabled, hovered, selected, hoverLerp);
        if (iconTexture != null && iconWidth > 0 && iconHeight > 0) {
            int ix = getAbsoluteX() + (width - iconWidth) / 2;
            int iy = getAbsoluteY() + (height - iconHeight) / 2;
            gfx.drawTextureRegion(iconTexture, ix, iy, iconWidth, iconHeight, iconU, iconV, iconWidth, iconHeight, iconTexWidth, iconTexHeight);
        }
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (!super.onMouseClick(mouseX, mouseY, mouseButton)) {
            if (isMouseOver(mouseX, mouseY) && mouseButton == 0) {
                playClickSound();
                if (onClick != null) {
                    onClick.run();
                }
                return true;
            }
        }
        return false;
    }

    protected void playClickSound() {
        if (mc != null && mc.getSoundHandler() != null) {
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    public void setText(String text) { this.text = text; }
    public String getText() { return text; }
    public void setOnClick(Runnable onClick) { this.onClick = onClick; }
}
