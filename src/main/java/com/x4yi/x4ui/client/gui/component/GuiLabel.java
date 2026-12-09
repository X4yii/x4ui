package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;

public class GuiLabel extends GuiComponent {
    protected String text;
    protected int color;
    protected boolean useThemeColor;
    protected Boolean shadow = null;
    protected boolean centered;

    public GuiLabel(int x, int y, String text, int color) {
        super(x, y, 0, 10);
        this.text = text;
        this.color = color;
        this.useThemeColor = false;
        this.centered = false;
        updateDimensions();
    }

    public static GuiLabel of(String text) {
        GuiLabel label = new GuiLabel(0, 0, text, 0xFFE6E8EC);
        label.useThemeColor = true;
        return label;
    }

    public static GuiLabel of(String text, int color) {
        return new GuiLabel(0, 0, text, color);
    }

    public GuiLabel setCentered(boolean centered) {
        this.centered = centered;
        return this;
    }

    public GuiLabel withShadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public GuiLabel withThemeColor() {
        this.useThemeColor = true;
        return this;
    }

    public void setText(String text) {
        this.text = text;
        updateDimensions();
    }

    public GuiLabel setColor(int color) {
        this.color = color;
        this.useThemeColor = false;
        return this;
    }

    public int getResolvedColor() {
        return useThemeColor ? getTheme().getTextColor() : color;
    }

    public boolean isShadowEnabled() {
        return shadow != null ? shadow : getTheme().hasPanelTextShadow();
    }

    public String getText() {
        return text;
    }

    @Override
    public GuiLabel withFont(IFont font) {
        super.withFont(font);
        updateDimensions();
        return this;
    }

    @Override
    public GuiLabel withFont(String fontName) {
        super.withFont(fontName);
        updateDimensions();
        return this;
    }

    @Override
    protected void onAttached(GuiComponent parent) {
        super.onAttached(parent);
        updateDimensions();
    }

    protected void updateDimensions() {
        if (text != null) {
            setWidth(getFont().getWidth(text));
            setHeight(getFont().getHeight());
        } else {
            setWidth(0);
            setHeight(getFont().getHeight());
        }
        requestLayout();
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        int drawColor = getResolvedColor();
        boolean drawShadow = isShadowEnabled();
        if (centered) {
            gfx.drawStringCentered(text, absX + width / 2.0f, absY, drawColor, drawShadow);
        } else {
            gfx.drawString(text, absX, absY, drawColor, drawShadow);
        }
    }
}
