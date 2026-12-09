package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.utils.ITheme;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class GuiButton extends GuiComponent {
    public enum Variant {
        DEFAULT, PRIMARY, SECONDARY, SUCCESS, DANGER, GHOST
    }

    public enum IconPlacement {
        CENTER, LEFT, RIGHT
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
    protected float iconUWidth = 0.0f;
    protected float iconVHeight = 0.0f;
    protected int iconWidth = 0;
    protected int iconHeight = 0;
    protected int iconTexWidth = 256;
    protected int iconTexHeight = 256;
    protected IconPlacement iconPlacement = IconPlacement.CENTER;
    protected int iconGap = 4;
    protected ItemStack itemIcon = ItemStack.EMPTY;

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
        return withIcon(texture, u, v, iconW, iconH, iconW, iconH, texW, texH, this.iconPlacement);
    }

    public GuiButton withIcon(ResourceLocation texture, float u, float v, float uW, float vH,
                              int drawW, int drawH, int texW, int texH, IconPlacement placement) {
        this.iconTexture = texture;
        this.iconU = u;
        this.iconV = v;
        this.iconUWidth = Math.max(0.0f, uW);
        this.iconVHeight = Math.max(0.0f, vH);
        this.iconWidth = Math.max(0, drawW);
        this.iconHeight = Math.max(0, drawH);
        this.iconTexWidth = Math.max(1, texW);
        this.iconTexHeight = Math.max(1, texH);
        this.iconPlacement = placement != null ? placement : IconPlacement.CENTER;
        return this;
    }

    public GuiButton withIconPlacement(IconPlacement placement) {
        this.iconPlacement = placement != null ? placement : IconPlacement.CENTER;
        return this;
    }

    public GuiButton withIconGap(int gap) {
        this.iconGap = Math.max(0, gap);
        return this;
    }

    public GuiButton withItemIcon(ItemStack stack) {
        this.itemIcon = stack != null ? stack : ItemStack.EMPTY;
        if (!this.itemIcon.isEmpty() && this.iconWidth == 0 && this.iconHeight == 0) {
            this.iconWidth = 16;
            this.iconHeight = 16;
        }
        return this;
    }

    public IconPlacement getIconPlacement() { return iconPlacement; }
    public int getIconGap() { return iconGap; }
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

    private boolean hasIcon() {
        return (iconTexture != null && iconWidth > 0 && iconHeight > 0) || (itemIcon != null && !itemIcon.isEmpty());
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        boolean hovered = isMouseOver(mouseX, mouseY) && enabled;
        float dt = lastDeltaTime > 0.0f ? lastDeltaTime : UIConstants.DEFAULT_DELTA_TIME;
        float speed = Math.min(1.0f, UIConstants.HOVER_LERP_SPEED * dt);
        hoverLerp = hovered ? Math.min(1.0f, hoverLerp + speed) : Math.max(0.0f, hoverLerp - speed);
        int ax = getAbsoluteX();
        int ay = getAbsoluteY();
        boolean iconPresent = hasIcon();
        boolean hasText = text != null && !text.isEmpty();
        boolean inlineIcon = iconPresent && hasText && iconPlacement != IconPlacement.CENTER;
        ITheme theme = getTheme();
        theme.drawButton(gfx, ax, ay, width, height, inlineIcon ? "" : text, variant, enabled, hovered, selected, hoverLerp);
        if (!iconPresent) return;

        int drawIconW = iconWidth > 0 ? iconWidth : 16;
        int drawIconH = iconHeight > 0 ? iconHeight : 16;
        int iy = ay + (height - drawIconH) / 2;
        if (!inlineIcon) {
            int ix = ax + (width - drawIconW) / 2;
            drawIcon(gfx, ix, iy, drawIconW, drawIconH);
            return;
        }
        int textW = gfx.getStringWidth(text);
        int totalW = drawIconW + iconGap + textW;
        int startX = ax + (width - totalW) / 2;
        int ix = (iconPlacement == IconPlacement.LEFT) ? startX : (startX + textW + iconGap);
        int tx = (iconPlacement == IconPlacement.LEFT) ? (startX + drawIconW + iconGap) : startX;
        drawIcon(gfx, ix, iy, drawIconW, drawIconH);
        int textColor = enabled ? (selected ? 0xFFFFFFFF : theme.getTextColor()) : theme.getDisabledTextColor();
        if (theme instanceof com.x4yi.x4ui.client.gui.utils.ClassicTheme) {
            textColor = !enabled ? theme.getDisabledTextColor() : ((hovered || selected) ? 0xFFFFFFA0 : 0xFFE0E0E0);
        }
        float ty = ay + (height - gfx.getFontHeight()) / 2.0f;
        gfx.drawString(text, tx, ty, textColor, theme instanceof com.x4yi.x4ui.client.gui.utils.ClassicTheme);
    }

    private void drawIcon(IGraphics gfx, int ix, int iy, int drawW, int drawH) {
        if (iconTexture != null && drawW > 0 && drawH > 0) {
            float uW = iconUWidth > 0.0f ? iconUWidth : drawW;
            float vH = iconVHeight > 0.0f ? iconVHeight : drawH;
            gfx.drawTextureRegion(iconTexture, ix, iy, drawW, drawH, iconU, iconV, uW, vH, iconTexWidth, iconTexHeight);
        } else if (itemIcon != null && !itemIcon.isEmpty()) {
            gfx.drawItemStack(itemIcon, ix, iy);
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
