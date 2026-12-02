package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

import java.util.List;

public class ClassicTheme extends DefaultTheme {
    public static final ClassicTheme INSTANCE = new ClassicTheme();

    private static final ResourceLocation WIDGETS_TEX = new ResourceLocation("minecraft", "textures/gui/widgets.png");
    private static final int WIDGETS_TEX_SIZE = 256;
    private static final int BTN_TEX_W = 200;
    private static final int BTN_TEX_H = 20;
    private static final int BTN_V_DISABLED = 46;
    private static final int BTN_V_NORMAL = 66;
    private static final int BTN_V_HOVER = 86;
    private static final Insets BTN_SLICE = new Insets(3);
    private static final int SLIDER_KNOB_W = 8;

    private static final int TEXT_NORMAL = 0xFFE0E0E0;
    private static final int TEXT_HOVER = 0xFFFFFFA0;
    private static final int TEXT_DISABLED = 0xFFA0A0A0;
    private static final int PANEL_FACE = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_SHADOW = 0xFF555555;
    private static final int PANEL_OUTLINE = 0xFF000000;
    private static final int SLOT_BG = 0xFF8B8B8B;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int TOOLTIP_BG = 0xF0100010;
    private static final int TOOLTIP_BORDER_TOP = 0x505000FF;
    private static final int TOOLTIP_BORDER_BOTTOM = 0x5028007F;

    @Override public int getTooltipBackgroundColor() { return TOOLTIP_BG; }
    @Override public int getTooltipBorderColor() { return TOOLTIP_BORDER_TOP; }
    @Override public int getTooltipTextColor() { return 0xFFFFFFFF; }
    @Override public int getTooltipPadding() { return 4; }
    @Override public int getBackgroundColor() { return PANEL_FACE; }
    @Override public int getTextColor() { return 0xFF404040; }
    @Override public int getDisabledTextColor() { return TEXT_DISABLED; }
    @Override public int getCardBackgroundColor() { return PANEL_FACE; }
    @Override public int getCardBorderColor() { return PANEL_SHADOW; }
    @Override public int getTextInputBackgroundColor() { return 0xFF000000; }
    @Override public int getTextInputBorderColor() { return 0xFFA0A0A0; }
    @Override public int getTextInputFocusedBorderColor() { return 0xFFFFFFFF; }
    @Override public int getTextInputTextColor() { return TEXT_NORMAL; }
    @Override public int getScrollbarTrackColor() { return 0xFF000000; }
    @Override public int getScrollbarThumbColor() { return 0xFF808080; }
    @Override public int getScrollbarThumbHoverColor() { return 0xFFC0C0C0; }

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
            super.drawPanel(gfx, x, y, width, height, backgroundColor, borderColor, borderWidth, borderSides, CornerRadii.ZERO, false);
            return;
        }
        if (width < 4 || height < 4) {
            gfx.drawRect(x, y, width, height, PANEL_FACE);
            return;
        }
        gfx.drawRect(x + 1, y + 1, width - 2, height - 2, PANEL_FACE);
        gfx.drawRect(x + 1, y, width - 2, 1, PANEL_OUTLINE);
        gfx.drawRect(x + 1, y + height - 1, width - 2, 1, PANEL_OUTLINE);
        gfx.drawRect(x, y + 1, 1, height - 2, PANEL_OUTLINE);
        gfx.drawRect(x + width - 1, y + 1, 1, height - 2, PANEL_OUTLINE);

        gfx.drawRect(x + 1, y + 1, width - 3, 2, PANEL_LIGHT);
        gfx.drawRect(x + 1, y + 1, 2, height - 3, PANEL_LIGHT);
        gfx.drawRect(x + 2, y + height - 3, width - 3, 2, PANEL_SHADOW);
        gfx.drawRect(x + width - 3, y + 2, 2, height - 3, PANEL_SHADOW);
    }

    @Override
    public void drawButton(IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                           boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        int v = !enabled ? BTN_V_DISABLED : ((hovered || selected) ? BTN_V_HOVER : BTN_V_NORMAL);
        gfx.drawNineSliceRegion(WIDGETS_TEX, x, y, width, height, 0, v, BTN_TEX_W, BTN_TEX_H, BTN_SLICE, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        if (text != null && !text.isEmpty()) {
            int textColor = !enabled ? TEXT_DISABLED : ((hovered || selected) ? TEXT_HOVER : TEXT_NORMAL);
            gfx.drawStringCentered(text, x + width / 2.0f, y + (height - gfx.getFontHeight()) / 2.0f, textColor, true);
        }
    }

    @Override
    public void drawSlider(IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                           boolean enabled, boolean hovered, boolean dragging, String label) {
        if (width <= 0 || height <= 0) return;
        double safePerc = Double.isFinite(percentage) ? Math.max(0.0, Math.min(1.0, percentage)) : 0.0;
        gfx.drawNineSliceRegion(WIDGETS_TEX, x, y, width, height, 0, BTN_V_DISABLED, BTN_TEX_W, BTN_TEX_H, BTN_SLICE, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        int knobV = !enabled ? BTN_V_DISABLED : ((hovered || dragging) ? BTN_V_HOVER : BTN_V_NORMAL);
        if (horizontal) {
            int knobW = Math.min(SLIDER_KNOB_W, width);
            int knobX = x + (int) Math.round(safePerc * Math.max(0, width - knobW));
            gfx.drawNineSliceRegion(WIDGETS_TEX, knobX, y, knobW, height, 0, knobV, BTN_TEX_W, BTN_TEX_H, BTN_SLICE, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        } else {
            int knobH = Math.min(SLIDER_KNOB_W, height);
            int knobY = y + (int) Math.round((1.0 - safePerc) * Math.max(0, height - knobH));
            gfx.drawNineSliceRegion(WIDGETS_TEX, x, knobY, width, knobH, 0, knobV, BTN_TEX_W, BTN_TEX_H, BTN_SLICE, WIDGETS_TEX_SIZE, WIDGETS_TEX_SIZE);
        }
        if (label != null && !label.isEmpty()) {
            int textColor = !enabled ? TEXT_DISABLED : ((hovered || dragging) ? TEXT_HOVER : TEXT_NORMAL);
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
        String stateText = state ? "ON" : "OFF";
        String fullText = (label != null && !label.isEmpty()) ? (label + ": " + stateText) : stateText;
        drawButton(gfx, x, y, width, height, fullText, GuiButton.Variant.DEFAULT, enabled, hovered, false, hovered ? 1.0f : 0.0f);
    }

    @Override
    public void drawSlot(IGraphics gfx, int x, int y, int width, int height) {
        gfx.drawRect(x, y, width, height, SLOT_BG);
        gfx.drawRect(x, y, width - 1, 1, SLOT_DARK);
        gfx.drawRect(x, y, 1, height - 1, SLOT_DARK);
        gfx.drawRect(x + 1, y + height - 1, width - 1, 1, SLOT_LIGHT);
        gfx.drawRect(x + width - 1, y + 1, 1, height - 1, SLOT_LIGHT);
    }

    @Override
    public void drawScrollbar(IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                              int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        gfx.drawRect(trackX, trackY, trackWidth, trackHeight, 0xFF000000);
        gfx.drawRect(trackX, thumbY, trackWidth, thumbHeight, 0xFF808080);
        if (trackWidth > 1 && thumbHeight > 1) {
            gfx.drawRect(trackX, thumbY, trackWidth - 1, thumbHeight - 1, (hovered || dragging) ? 0xFFE0E0E0 : 0xFFC0C0C0);
        }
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

        gfx.drawRect(x - 1, y - 2, w + 2, 1, TOOLTIP_BG);
        gfx.drawRect(x - 1, y + h + 1, w + 2, 1, TOOLTIP_BG);
        gfx.drawRect(x - 1, y - 1, w + 2, h + 2, TOOLTIP_BG);
        gfx.drawRect(x - 2, y - 1, 1, h + 2, TOOLTIP_BG);
        gfx.drawRect(x + w + 1, y - 1, 1, h + 2, TOOLTIP_BG);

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
