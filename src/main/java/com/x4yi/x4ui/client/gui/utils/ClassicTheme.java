package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import com.x4yi.x4ui.client.gui.component.GuiProgressBar;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

import java.util.List;

public class ClassicTheme extends DefaultTheme {
    public static final ClassicTheme INSTANCE = new ClassicTheme();

    protected static final ResourceLocation WIDGETS_TEX = new ResourceLocation("minecraft", "textures/gui/widgets.png");
    protected static final int WIDGETS_TEX_SIZE = 256;
    protected static final int BTN_TEX_W = 200;
    protected static final int BTN_TEX_H = 20;
    protected static final int BTN_V_DISABLED = 46;
    protected static final int BTN_V_NORMAL = 66;
    protected static final int BTN_V_HOVER = 86;
    protected static final Insets BTN_SLICE = new Insets(3);
    protected static final int SLIDER_KNOB_W = 8;

    protected static final int TEXT_NORMAL = 0xFFE0E0E0;
    protected static final int TEXT_HOVER = 0xFFFFFFA0;
    protected static final int TEXT_DISABLED = 0xFFA0A0A0;
    protected static final int PANEL_FACE = 0xFFC6C6C6;
    protected static final int PANEL_LIGHT = 0xFFFFFFFF;
    protected static final int PANEL_SHADOW = 0xFF555555;
    protected static final int PANEL_OUTLINE = 0xFF000000;
    protected static final int SLOT_BG = 0xFF8B8B8B;
    protected static final int SLOT_DARK = 0xFF373737;
    protected static final int SLOT_LIGHT = 0xFFFFFFFF;
    protected static final int TOOLTIP_BG = 0xF0100010;
    protected static final int TOOLTIP_BORDER_TOP = 0x505000FF;
    protected static final int TOOLTIP_BORDER_BOTTOM = 0x5028007F;

    protected ResourceLocation getWidgetsTexture() { return WIDGETS_TEX; }
    protected Insets getButtonSlice() { return BTN_SLICE; }
    protected int getPanelFaceColor() { return PANEL_FACE; }
    protected int getPanelLightColor() { return PANEL_LIGHT; }
    protected int getPanelShadowColor() { return PANEL_SHADOW; }
    protected int getPanelOutlineColor() { return PANEL_OUTLINE; }
    protected int getSlotBackgroundColor() { return SLOT_BG; }
    protected int getSlotDarkColor() { return SLOT_DARK; }
    protected int getSlotLightColor() { return SLOT_LIGHT; }
    protected int getButtonTextNormalColor() { return TEXT_NORMAL; }
    protected int getButtonTextHoverColor() { return TEXT_HOVER; }

    protected int getVariantTint(GuiButton.Variant variant) {
        if (variant == null) return 0xFFFFFFFF;
        switch (variant) {
            case PRIMARY: return 0xFFD8E6FF;
            case SECONDARY: return 0xFFE6DCFF;
            case SUCCESS: return 0xFFD4F5DC;
            case DANGER: return 0xFFFFD4D4;
            default: return 0xFFFFFFFF;
        }
    }

    protected String getToggleOnText() {
        return translateOrFallback("options.on", "ON");
    }

    protected String getToggleOffText() {
        return translateOrFallback("options.off", "OFF");
    }

    private static String translateOrFallback(String key, String fallback) {
        try {
            if (I18n.hasKey(key)) {
                String val = I18n.format(key);
                if (val != null && !val.isEmpty() && !val.equals(key)) {
                    return val;
                }
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    @Override public int getTooltipBackgroundColor() { return TOOLTIP_BG; }
    @Override public int getTooltipBorderColor() { return TOOLTIP_BORDER_TOP; }
    @Override public int getTooltipTextColor() { return 0xFFFFFFFF; }
    @Override public int getTooltipPadding() { return 4; }
    @Override public int getBackgroundColor() { return getPanelFaceColor(); }
    @Override public int getTextColor() { return 0xFF404040; }
    @Override public int getDisabledTextColor() { return TEXT_DISABLED; }
    @Override public int getCardBackgroundColor() { return getPanelFaceColor(); }
    @Override public int getCardBorderColor() { return getPanelShadowColor(); }
    @Override public int getTextInputBackgroundColor() { return 0xFF000000; }
    @Override public int getTextInputBorderColor() { return 0xFFA0A0A0; }
    @Override public int getTextInputFocusedBorderColor() { return 0xFFFFFFFF; }
    @Override public int getTextInputTextColor() { return TEXT_NORMAL; }
    @Override public int getScrollbarTrackColor() { return 0xFF000000; }
    @Override public int getScrollbarThumbColor() { return 0xFF808080; }
    @Override public int getScrollbarThumbHoverColor() { return 0xFFC0C0C0; }
    @Override public int getSliderTrackColor() { return getSlotBackgroundColor(); }
    @Override public int getSliderFillColor() { return 0xFF4CAF50; }
    @Override public boolean hasPanelTextShadow() { return false; }

    @Override
    public void drawScreenBackground(IGraphics gfx, int width, int height, ScreenBackdrop backdrop, int customDimColor) {
        if (backdrop == ScreenBackdrop.NONE) return;
        if (backdrop == ScreenBackdrop.VANILLA_DIRT) {
            gfx.drawTiledTexture(VANILLA_DIRT_TEX, 0, 0, width, height, 32, 32, 0xFF404040);
        } else if (backdrop == ScreenBackdrop.DIM) {
            gfx.drawRect(0, 0, width, height, customDimColor);
        } else {
            gfx.drawGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
        }
    }

    @Override
    public void drawPanel(IGraphics gfx, int x, int y, int width, int height, int backgroundColor, int borderColor,
                          int borderWidth, int borderSides, CornerRadii cornerRadii, boolean themedCard) {
        if (!themedCard) {
            super.drawPanel(gfx, x, y, width, height, backgroundColor, borderColor, borderWidth, borderSides, cornerRadii, false);
            return;
        }
        int face = getPanelFaceColor();
        if (width < 4 || height < 4) {
            gfx.drawRect(x, y, width, height, face);
            return;
        }
        int outline = getPanelOutlineColor();
        int light = getPanelLightColor();
        int shadow = getPanelShadowColor();
        gfx.drawRect(x + 1, y + 1, width - 2, height - 2, face);
        gfx.drawRect(x + 1, y, width - 2, 1, outline);
        gfx.drawRect(x + 1, y + height - 1, width - 2, 1, outline);
        gfx.drawRect(x, y + 1, 1, height - 2, outline);
        gfx.drawRect(x + width - 1, y + 1, 1, height - 2, outline);

        gfx.drawRect(x + 1, y + 1, width - 3, 2, light);
        gfx.drawRect(x + 1, y + 1, 2, height - 3, light);
        gfx.drawRect(x + 2, y + height - 3, width - 3, 2, shadow);
        gfx.drawRect(x + width - 3, y + 2, 2, height - 3, shadow);
    }

    @Override
    public void drawButton(IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                           boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        GuiButton.Variant resolved = variant != null ? variant : GuiButton.Variant.DEFAULT;
        if (resolved != GuiButton.Variant.GHOST) {
            int v = !enabled ? BTN_V_DISABLED : ((hovered || selected) ? BTN_V_HOVER : BTN_V_NORMAL);
            int tint = enabled ? getVariantTint(resolved) : 0xFFFFFFFF;
            boolean tinted = tint != 0xFFFFFFFF;
            if (tinted) gfx.pushColorTint(tint);
            gfx.drawNineSliceRegion(getWidgetsTexture(), x, y, width, height, 0, v, BTN_TEX_W, BTN_TEX_H, getButtonSlice(), WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
            if (tinted) gfx.popColorTint();
        } else if (hovered || selected) {
            gfx.drawRect(x, y, width, height, 0x33FFFFFF);
        }
        if (text != null && !text.isEmpty()) {
            int textColor = !enabled ? getDisabledTextColor() : ((hovered || selected) ? getButtonTextHoverColor() : getButtonTextNormalColor());
            gfx.drawStringCentered(text, x + width / 2.0f, y + (height - gfx.getFontHeight()) / 2.0f, textColor, true);
        }
    }

    @Override
    public void drawSlider(IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                           boolean enabled, boolean hovered, boolean dragging, String label) {
        if (width <= 0 || height <= 0) return;
        double safePerc = Double.isFinite(percentage) ? Math.max(0.0, Math.min(1.0, percentage)) : 0.0;
        ResourceLocation widgets = getWidgetsTexture();
        Insets slice = getButtonSlice();
        gfx.drawNineSliceRegion(widgets, x, y, width, height, 0, BTN_V_DISABLED, BTN_TEX_W, BTN_TEX_H, slice, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        int knobV = !enabled ? BTN_V_DISABLED : ((hovered || dragging) ? BTN_V_HOVER : BTN_V_NORMAL);
        if (horizontal) {
            int knobW = Math.min(SLIDER_KNOB_W, width);
            int knobX = x + (int) Math.round(safePerc * Math.max(0, width - knobW));
            gfx.drawNineSliceRegion(widgets, knobX, y, knobW, height, 0, knobV, BTN_TEX_W, BTN_TEX_H, slice, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        } else {
            int knobH = Math.min(SLIDER_KNOB_W, height);
            int knobY = y + (int) Math.round((1.0 - safePerc) * Math.max(0, height - knobH));
            gfx.drawNineSliceRegion(widgets, x, knobY, width, knobH, 0, knobV, BTN_TEX_W, BTN_TEX_H, slice, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        }
        if (label != null && !label.isEmpty()) {
            int textColor = !enabled ? getDisabledTextColor() : ((hovered || dragging) ? getButtonTextHoverColor() : getButtonTextNormalColor());
            gfx.drawStringCentered(label, x + width / 2.0f, y + (height - gfx.getFontHeight()) / 2.0f, textColor, true);
        }
    }

    @Override
    public void drawTextInput(IGraphics gfx, int x, int y, int width, int height, String text, String placeholder,
                              int lineScrollOffset, int cursorPosition, int selectionEnd, boolean focused, boolean cursorVisible) {
        String safeText = text != null ? text : "";
        int scroll = MathHelper.clamp(lineScrollOffset, 0, safeText.length());
        gfx.drawRect(x, y, width, height, focused ? getTextInputFocusedBorderColor() : getTextInputBorderColor());
        gfx.drawRect(x + 1, y + 1, Math.max(0, width - 2), Math.max(0, height - 2), getTextInputBackgroundColor());
        int fontHeight = gfx.getFontHeight();
        int textY = y + (height - fontHeight) / 2;
        int textX = x + UIConstants.TEXT_INPUT_PADDING_X;
        int innerWidth = Math.max(1, width - UIConstants.TEXT_INPUT_INNER_MARGIN);
        if (safeText.isEmpty() && !focused && placeholder != null && !placeholder.isEmpty()) {
            gfx.drawString(gfx.trimStringToWidth(placeholder, innerWidth), textX, textY, 0xFF707070, true);
            return;
        }
        String visibleText = gfx.trimStringToWidth(safeText.substring(scroll), innerWidth);
        int cursorRel = cursorPosition - scroll;
        int selEndRel = selectionEnd - scroll;
        if (selectionEnd != cursorPosition) {
            int selStart = MathHelper.clamp(Math.min(cursorRel, selEndRel), 0, visibleText.length());
            int selEnd = MathHelper.clamp(Math.max(cursorRel, selEndRel), 0, visibleText.length());
            if (selStart != selEnd) {
                int startX = textX + gfx.getStringWidth(visibleText.substring(0, selStart));
                int endX = textX + gfx.getStringWidth(visibleText.substring(0, selEnd));
                gfx.drawRect(startX, textY - 1, endX - startX, fontHeight + 2, 0xFF0000FF);
            }
        }
        int textCol = getTextInputTextColor();
        gfx.drawString(visibleText, textX, textY, textCol, true);
        if (cursorVisible && cursorRel >= 0 && cursorRel <= visibleText.length()) {
            int cursorX = textX + gfx.getStringWidth(visibleText.substring(0, cursorRel));
            if (cursorPosition < safeText.length()) {
                gfx.drawRect(cursorX, textY - 1, 1, fontHeight + 2, 0xFFD0D0D0);
            } else {
                gfx.drawString("_", cursorX, textY, textCol, true);
            }
        }
    }

    @Override
    public void drawToggle(IGraphics gfx, int x, int y, int width, int height, String label, boolean state,
                           float animationLerp, boolean enabled, boolean hovered) {
        String stateText = state ? getToggleOnText() : getToggleOffText();
        String fullText = (label != null && !label.isEmpty()) ? (label + ": " + stateText) : stateText;
        drawButton(gfx, x, y, width, height, fullText, GuiButton.Variant.DEFAULT, enabled, hovered, false, hovered ? 1.0f : 0.0f);
    }

    @Override
    public void drawSlot(IGraphics gfx, int x, int y, int width, int height) {
        gfx.drawRect(x, y, width, height, getSlotBackgroundColor());
        gfx.drawRect(x, y, width - 1, 1, getSlotDarkColor());
        gfx.drawRect(x, y, 1, height - 1, getSlotDarkColor());
        gfx.drawRect(x + 1, y + height - 1, width - 1, 1, getSlotLightColor());
        gfx.drawRect(x + width - 1, y + 1, 1, height - 1, getSlotLightColor());
    }

    @Override
    public void drawScrollbar(IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                              int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        gfx.drawRect(trackX, trackY, trackWidth, trackHeight, getScrollbarTrackColor());
        gfx.drawRect(trackX, thumbY, trackWidth, thumbHeight, getScrollbarThumbColor());
        if (trackWidth > 1 && thumbHeight > 1) {
            gfx.drawRect(trackX, thumbY, trackWidth - 1, thumbHeight - 1, (hovered || dragging) ? 0xFFE0E0E0 : getScrollbarThumbHoverColor());
        }
    }

    @Override
    public void drawProgressBar(IGraphics gfx, int x, int y, int width, int height, float progress,
                                GuiProgressBar.Direction direction, int customBgColor, int customFillColor) {
        if (width <= 0 || height <= 0) return;
        int bg = customBgColor != 0 ? customBgColor : getSlotBackgroundColor();
        int fill = customFillColor != 0 ? customFillColor : getSliderFillColor();
        if (width >= 4 && height >= 4) {
            gfx.drawRect(x, y, width, height, bg);
            gfx.drawRect(x, y, width - 1, 1, getSlotDarkColor());
            gfx.drawRect(x, y, 1, height - 1, getSlotDarkColor());
            gfx.drawRect(x + 1, y + height - 1, width - 1, 1, getSlotLightColor());
            gfx.drawRect(x + width - 1, y + 1, 1, height - 1, getSlotLightColor());
            float clamped = Float.isFinite(progress) ? Math.max(0.0f, Math.min(1.0f, progress)) : 0.0f;
            if (clamped <= 0.0f) return;
            int innerX = x + 1;
            int innerY = y + 1;
            int innerW = width - 2;
            int innerH = height - 2;
            GuiProgressBar.Direction dir = direction != null ? direction : GuiProgressBar.Direction.LEFT_TO_RIGHT;
            int fillW = Math.round(innerW * clamped);
            int fillH = Math.round(innerH * clamped);
            switch (dir) {
                case LEFT_TO_RIGHT:
                    if (fillW > 0) gfx.drawRect(innerX, innerY, fillW, innerH, fill);
                    break;
                case RIGHT_TO_LEFT:
                    if (fillW > 0) gfx.drawRect(innerX + innerW - fillW, innerY, fillW, innerH, fill);
                    break;
                case BOTTOM_TO_TOP:
                    if (fillH > 0) gfx.drawRect(innerX, innerY + innerH - fillH, innerW, fillH, fill);
                    break;
                case TOP_TO_BOTTOM:
                    if (fillH > 0) gfx.drawRect(innerX, innerY, innerW, fillH, fill);
                    break;
            }
            return;
        }
        super.drawProgressBar(gfx, x, y, width, height, progress, direction, bg, fill);
    }

    @Override
    public void drawTooltip(IGraphics gfx, List<String> textLines, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (textLines == null || textLines.isEmpty()) return;
        int pad = getTooltipPadding();
        int gap = getTooltipGap();
        int fontHeight = gfx.getFontHeight();
        int maxTextWidth = 0;
        for (String line : textLines) {
            int w = gfx.getStringWidth(line);
            if (w > maxTextWidth) maxTextWidth = w;
        }
        int w = maxTextWidth + pad * 2;
        int h = textLines.size() * (fontHeight + gap) - gap + pad * 2;
        int x = clampTooltipX(mouseX, w, screenWidth);
        int y = clampTooltipY(mouseY, h, screenHeight);

        int bg = getTooltipBackgroundColor();
        gfx.drawRect(x - 1, y - 2, w + 2, 1, bg);
        gfx.drawRect(x - 1, y + h + 1, w + 2, 1, bg);
        gfx.drawRect(x - 1, y - 1, w + 2, h + 2, bg);
        gfx.drawRect(x - 2, y - 1, 1, h + 2, bg);
        gfx.drawRect(x + w + 1, y - 1, 1, h + 2, bg);

        gfx.drawGradient(x - 1, y, 1, h, TOOLTIP_BORDER_TOP, TOOLTIP_BORDER_BOTTOM);
        gfx.drawGradient(x + w, y, 1, h, TOOLTIP_BORDER_TOP, TOOLTIP_BORDER_BOTTOM);
        gfx.drawRect(x - 1, y - 1, w + 2, 1, TOOLTIP_BORDER_TOP);
        gfx.drawRect(x - 1, y + h, w + 2, 1, TOOLTIP_BORDER_BOTTOM);

        int lineY = y + pad;
        for (String line : textLines) {
            gfx.drawString(line, x + pad, lineY, getTooltipTextColor(), true);
            lineY += fontHeight + gap;
        }
    }
}
