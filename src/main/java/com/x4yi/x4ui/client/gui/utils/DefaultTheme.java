package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.base.GuiBaseScreen;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiProgressBar;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

import java.util.List;

public class DefaultTheme implements ITheme {
    public static final DefaultTheme INSTANCE = new DefaultTheme();
    protected static final ResourceLocation VANILLA_DIRT_TEX = new ResourceLocation("minecraft", "textures/gui/options_background.png");

    @Override public int getTooltipBackgroundColor() { return 0xFF101216; }
    @Override public int getTooltipBorderColor() { return 0xFF2E3442; }
    @Override public int getTooltipTextColor() { return 0xFFF3F4F6; }
    @Override public int getTooltipPadding() { return 5; }
    @Override public int getTooltipGap() { return 2; }
    @Override public int getPrimaryColor() { return 0xFF3B82F6; }
    @Override public int getSecondaryColor() { return 0xFF2563EB; }
    @Override public int getBackgroundColor() { return 0xFF14161B; }
    @Override public int getTextColor() { return 0xFFE5E7EB; }
    @Override public int getDisabledTextColor() { return 0xFF6B7280; }
    @Override public int getButtonBackgroundColor() { return 0xFF232732; }
    @Override public int getButtonHoverColor() { return 0xFF2E3443; }
    @Override public int getButtonDisabledColor() { return 0xFF1A1D24; }
    @Override public int getButtonPrimaryColor() { return getPrimaryColor(); }
    @Override public int getButtonSecondaryColor() { return getSecondaryColor(); }
    @Override public int getButtonSuccessColor() { return 0xFF10B981; }
    @Override public int getButtonDangerColor() { return 0xFFEF4444; }
    @Override public int getCardBackgroundColor() { return 0xFF1B1E26; }
    @Override public int getCardBorderColor() { return 0xFF2A2F3D; }
    @Override public int getScrollbarTrackColor() { return 0xFF161920; }
    @Override public int getScrollbarThumbColor() { return 0xFF383F50; }
    @Override public int getScrollbarThumbHoverColor() { return 0xFF4F586E; }
    @Override public int getSliderTrackColor() { return 0xFF262B36; }
    @Override public int getSliderFillColor() { return 0xFF3B82F6; }
    @Override public int getSliderHandleColor() { return 0xFFF3F4F6; }
    @Override public int getSliderHandleHoverColor() { return 0xFFFFFFFF; }
    @Override public int getTextInputBackgroundColor() { return 0xFF101216; }
    @Override public int getTextInputBorderColor() { return 0xFF2E3442; }
    @Override public int getTextInputFocusedBorderColor() { return 0xFF3B82F6; }
    @Override public int getToggleOnColor() { return 0xFF10B981; }
    @Override public int getToggleOffColor() { return 0xFF374151; }

    @Override
    public void drawScreenBackground(IGraphics gfx, int width, int height, ScreenBackdrop backdrop, int customDimColor) {
        paintScreenBackground(this, gfx, width, height, backdrop, customDimColor);
    }

    static void paintScreenBackground(ITheme theme, IGraphics gfx, int width, int height, ScreenBackdrop backdrop, int customDimColor) {
        if (backdrop == ScreenBackdrop.NONE) return;
        if (backdrop == ScreenBackdrop.VANILLA_DIRT) {
            gfx.drawTiledTexture(VANILLA_DIRT_TEX, 0, 0, width, height, 32, 32, 0xFF404040);
        } else if (backdrop == ScreenBackdrop.VANILLA_GRADIENT) {
            gfx.drawGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
        } else {
            gfx.drawRect(0, 0, width, height, customDimColor);
        }
    }

    @Override
    public void drawPanel(IGraphics gfx, int x, int y, int width, int height, int backgroundColor, int borderColor,
                          int borderWidth, int borderSides, CornerRadii cornerRadii, boolean themedCard) {
        paintPanel(this, gfx, x, y, width, height, backgroundColor, borderColor, borderWidth, borderSides, cornerRadii, themedCard);
    }

    static void paintPanel(ITheme theme, IGraphics gfx, int x, int y, int width, int height, int backgroundColor, int borderColor,
                           int borderWidth, int borderSides, CornerRadii cornerRadii, boolean themedCard) {
        if ((backgroundColor & 0xFF000000) != 0) {
            if (cornerRadii != null && !cornerRadii.isZero()) {
                gfx.drawRoundedRect(x, y, width, height, cornerRadii, backgroundColor);
            } else {
                gfx.drawRect(x, y, width, height, backgroundColor);
            }
        }
        if (borderWidth > 0 && (borderSides & BorderSides.ALL) != 0 && (borderColor & 0xFF000000) != 0) {
            if (cornerRadii != null && !cornerRadii.isZero()) {
                gfx.drawRoundedBorder(x, y, width, height, cornerRadii, borderWidth, borderSides, borderColor);
            } else {
                gfx.drawBorder(x, y, width, height, borderWidth, borderSides, borderColor);
            }
        }
    }

    @Override
    public void drawButton(IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                           boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        paintButton(this, gfx, x, y, width, height, text, variant, enabled, hovered, selected, hoverLerp);
    }

    static void paintButton(ITheme theme, IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                            boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        int baseBg, baseHoverBg, idleBorder, hoverBorder;
        int primaryCol = theme.getPrimaryColor();
        GuiButton.Variant resolvedVariant = variant != null ? variant : GuiButton.Variant.DEFAULT;
        switch (resolvedVariant) {
            case PRIMARY:
                baseBg = theme.getButtonPrimaryColor();
                baseHoverBg = brightenColor(baseBg, UIConstants.BUTTON_HOVER_BRIGHTEN);
                idleBorder = baseBg;
                hoverBorder = baseHoverBg;
                break;
            case SECONDARY:
                baseBg = theme.getButtonSecondaryColor();
                baseHoverBg = brightenColor(baseBg, UIConstants.BUTTON_HOVER_BRIGHTEN);
                idleBorder = baseBg;
                hoverBorder = baseHoverBg;
                break;
            case SUCCESS:
                baseBg = theme.getButtonSuccessColor();
                baseHoverBg = brightenColor(baseBg, UIConstants.BUTTON_HOVER_BRIGHTEN);
                idleBorder = baseBg;
                hoverBorder = baseHoverBg;
                break;
            case DANGER:
                baseBg = theme.getButtonDangerColor();
                baseHoverBg = brightenColor(baseBg, UIConstants.BUTTON_HOVER_BRIGHTEN);
                idleBorder = baseBg;
                hoverBorder = baseHoverBg;
                break;
            case GHOST:
                baseBg = 0x00000000;
                baseHoverBg = theme.getButtonHoverColor();
                idleBorder = 0x00000000;
                hoverBorder = theme.getCardBorderColor();
                break;
            case DEFAULT:
            default:
                baseBg = theme.getButtonBackgroundColor();
                baseHoverBg = theme.getButtonHoverColor();
                idleBorder = theme.getCardBorderColor();
                hoverBorder = primaryCol;
                break;
        }
        if (selected) {
            baseBg = (resolvedVariant == GuiButton.Variant.GHOST) ? theme.getButtonHoverColor() : primaryCol;
            baseHoverBg = brightenColor(baseBg, UIConstants.BUTTON_HOVER_BRIGHTEN);
            idleBorder = primaryCol;
            hoverBorder = primaryCol;
        }
        if (!enabled) {
            baseBg = theme.getButtonDisabledColor();
            baseHoverBg = baseBg;
            idleBorder = theme.getCardBorderColor();
            hoverBorder = idleBorder;
        }
        int currentBg = lerpColor(baseBg, baseHoverBg, hoverLerp);
        int currentBorder = lerpColor(idleBorder, hoverBorder, hoverLerp);
        gfx.drawRect(x, y, width, height, currentBg);
        gfx.drawBorder(x, y, width, height, 1, currentBorder);
        if (selected && resolvedVariant == GuiButton.Variant.GHOST) {
            gfx.drawRoundedRect(x + 2, y + 3, 3, height - 6, 1, primaryCol);
        }
        int currentTextColor = enabled ? (selected ? 0xFFFFFFFF : theme.getTextColor()) : theme.getDisabledTextColor();
        if (text != null && !text.isEmpty()) {
            float textY = y + (height - gfx.getFontHeight()) / 2.0f;
            if (resolvedVariant == GuiButton.Variant.GHOST) {
                gfx.drawString(text, x + (selected ? 9 : 6), textY, currentTextColor, false);
            } else {
                gfx.drawStringCentered(text, x + width / 2.0f, textY, currentTextColor, false);
            }
        }
    }

    @Override
    public void drawSlider(IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                           boolean enabled, boolean hovered, boolean dragging, String label) {
        paintSlider(this, gfx, x, y, width, height, percentage, horizontal, enabled, hovered, dragging, label);
    }

    static void paintSlider(ITheme theme, IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                            boolean enabled, boolean hovered, boolean dragging, String label) {
        int hColor = (hovered || dragging) ? theme.getSliderHandleHoverColor() : theme.getSliderHandleColor();
        if (horizontal) {
            int trackY = y + height / 2 - 2;
            gfx.drawRect(x, trackY, width, 4, theme.getSliderTrackColor());
            int fillWidth = (int) (width * percentage);
            gfx.drawRect(x, trackY, fillWidth, 4, theme.getSliderFillColor());
            gfx.drawRect(x + fillWidth - 3, y, 6, height, hColor);
        } else {
            int trackX = x + width / 2 - 2;
            gfx.drawRect(trackX, y, 4, height, theme.getSliderTrackColor());
            int fillHeight = (int) (height * percentage);
            int fillY = y + height - fillHeight;
            gfx.drawRect(trackX, fillY, 4, fillHeight, theme.getSliderFillColor());
            gfx.drawRect(x, fillY - 3, width, 6, hColor);
        }
        if (label != null && !label.isEmpty()) {
            gfx.drawStringCentered(label, x + width / 2.0f, y + (height - gfx.getFontHeight()) / 2.0f, enabled ? theme.getTextColor() : theme.getDisabledTextColor(), true);
        }
    }

    @Override
    public void drawTextInput(IGraphics gfx, int x, int y, int width, int height, String text, String placeholder,
                              int lineScrollOffset, int cursorPosition, int selectionEnd, boolean focused, boolean cursorVisible) {
        paintTextInput(this, gfx, x, y, width, height, text, placeholder, lineScrollOffset, cursorPosition, selectionEnd, focused, cursorVisible);
    }

    static void paintTextInput(ITheme theme, IGraphics gfx, int x, int y, int width, int height, String text, String placeholder,
                               int lineScrollOffset, int cursorPosition, int selectionEnd, boolean focused, boolean cursorVisible) {
        String safeText = text != null ? text : "";
        int scroll = MathHelper.clamp(lineScrollOffset, 0, safeText.length());
        gfx.drawRect(x, y, width, height, theme.getTextInputBackgroundColor());
        gfx.drawBorder(x, y, width, height, 1, focused ? theme.getTextInputFocusedBorderColor() : theme.getTextInputBorderColor());
        int fontHeight = gfx.getFontHeight();
        int textY = y + (height - fontHeight) / 2;
        int textX = x + UIConstants.TEXT_INPUT_PADDING_X;
        int innerWidth = Math.max(1, width - UIConstants.TEXT_INPUT_INNER_MARGIN);
        if (safeText.isEmpty() && !focused && placeholder != null && !placeholder.isEmpty()) {
            gfx.drawString(gfx.trimStringToWidth(placeholder, innerWidth), textX, textY, theme.getDisabledTextColor(), false);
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
                int selColor = (theme.getTextInputFocusedBorderColor() & 0x00FFFFFF) | 0x66000000;
                gfx.drawRect(startX, textY - 1, endX - startX, fontHeight + 2, selColor);
            }
        }
        int inputTextColor = theme.getTextInputTextColor();
        gfx.drawString(visibleText, textX, textY, inputTextColor, false);
        if (cursorVisible && cursorRel >= 0 && cursorRel <= visibleText.length()) {
            int cursorX = textX + gfx.getStringWidth(visibleText.substring(0, cursorRel));
            gfx.drawRect(cursorX, textY - 1, 1, fontHeight + 2, inputTextColor);
        }
    }

    @Override
    public void drawToggle(IGraphics gfx, int x, int y, int width, int height, String label, boolean state,
                           float animationLerp, boolean enabled, boolean hovered) {
        paintToggle(this, gfx, x, y, width, height, label, state, animationLerp, enabled, hovered);
    }

    static void paintToggle(ITheme theme, IGraphics gfx, int x, int y, int width, int height, String label, boolean state,
                            float animationLerp, boolean enabled, boolean hovered) {
        int labelColor = (hovered && enabled) ? theme.getTextColor() : theme.getDisabledTextColor();
        int fontHeight = gfx.getFontHeight();
        if (label != null && !label.isEmpty()) {
            gfx.drawString(label, x, y + (height - fontHeight) / 2.0f, labelColor, false);
        }
        int badgeH = Math.max(12, fontHeight + 3);
        int badgeW = Math.max(26, Math.max(gfx.getStringWidth("ON"), gfx.getStringWidth("OFF")) + 8);
        int badgeX = x + width - badgeW;
        int badgeY = y + (height - badgeH) / 2;
        int currentColor = lerpColor(theme.getToggleOffColor(), theme.getToggleOnColor(), animationLerp);
        gfx.drawRoundedRect(badgeX, badgeY, badgeW, badgeH, Math.min(badgeH / 2, 4), currentColor);
        int tColor = lerpColor(theme.getDisabledTextColor(), theme.getTextColor(), animationLerp);
        gfx.drawStringCentered(state ? "ON" : "OFF", badgeX + badgeW / 2.0f, badgeY + (badgeH - fontHeight) / 2.0f + 1, tColor, false);
    }

    @Override
    public void drawSlot(IGraphics gfx, int x, int y, int width, int height) {
        paintSlot(this, gfx, x, y, width, height);
    }

    static void paintSlot(ITheme theme, IGraphics gfx, int x, int y, int width, int height) {
        gfx.drawRect(x, y, width, height, 0x55000000);
        gfx.drawBorder(x, y, width, height, 1, theme.getCardBorderColor());
    }

    @Override
    public void drawScrollbar(IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                              int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        paintScrollbar(this, gfx, trackX, trackY, trackWidth, trackHeight, thumbY, thumbHeight, hovered, dragging);
    }

    static void paintScrollbar(ITheme theme, IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                               int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        gfx.drawRect(trackX, trackY, trackWidth, trackHeight, theme.getScrollbarTrackColor());
        int color = dragging ? theme.getPrimaryColor() : (hovered ? theme.getScrollbarThumbHoverColor() : theme.getScrollbarThumbColor());
        gfx.drawRect(trackX, thumbY, trackWidth, thumbHeight, color);
    }

    @Override
    public void drawProgressBar(IGraphics gfx, int x, int y, int width, int height, float progress,
                                GuiProgressBar.Direction direction, int customBgColor, int customFillColor) {
        paintProgressBar(this, gfx, x, y, width, height, progress, direction, customBgColor, customFillColor);
    }

    static void paintProgressBar(ITheme theme, IGraphics gfx, int x, int y, int width, int height, float progress,
                                 GuiProgressBar.Direction direction, int customBgColor, int customFillColor) {
        if (width <= 0 || height <= 0) return;
        int bg = customBgColor != 0 ? customBgColor : theme.getSliderTrackColor();
        int fill = customFillColor != 0 ? customFillColor : theme.getSliderFillColor();
        if ((bg & 0xFF000000) != 0) {
            gfx.drawRect(x, y, width, height, bg);
        }
        float clamped = Float.isFinite(progress) ? Math.max(0.0f, Math.min(1.0f, progress)) : 0.0f;
        if (clamped <= 0.0f) return;
        GuiProgressBar.Direction dir = direction != null ? direction : GuiProgressBar.Direction.LEFT_TO_RIGHT;
        int fillW = Math.round(width * clamped);
        int fillH = Math.round(height * clamped);
        switch (dir) {
            case LEFT_TO_RIGHT:
                if (fillW > 0) gfx.drawRect(x, y, fillW, height, fill);
                break;
            case RIGHT_TO_LEFT:
                if (fillW > 0) gfx.drawRect(x + width - fillW, y, fillW, height, fill);
                break;
            case BOTTOM_TO_TOP:
                if (fillH > 0) gfx.drawRect(x, y + height - fillH, width, fillH, fill);
                break;
            case TOP_TO_BOTTOM:
                if (fillH > 0) gfx.drawRect(x, y, width, fillH, fill);
                break;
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
        int tooltipWidth = maxTextWidth + pad * 2;
        int tooltipHeight = textLines.size() * (fontHeight + gap) - gap + pad * 2;
        int x = clampTooltipX(mouseX, tooltipWidth, screenWidth);
        int y = clampTooltipY(mouseY, tooltipHeight, screenHeight);
        gfx.drawBorder(x, y, tooltipWidth, tooltipHeight, 1, getTooltipBorderColor());
        gfx.drawRect(x + 1, y + 1, tooltipWidth - 2, tooltipHeight - 2, getTooltipBackgroundColor());
        int lineY = y + pad;
        for (String line : textLines) {
            gfx.drawString(line, x + pad, lineY, getTooltipTextColor(), true);
            lineY += fontHeight + gap;
        }
    }

    @Override
    public void drawTooltipComponent(IGraphics gfx, GuiComponent component, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (component == null) return;
        float dt = GuiBaseScreen.deltaTime > 0.0f ? GuiBaseScreen.deltaTime : UIConstants.DEFAULT_DELTA_TIME;
        component.update(dt);
        int x = clampTooltipX(mouseX, component.getWidth(), screenWidth);
        int y = clampTooltipY(mouseY, component.getHeight(), screenHeight);
        component.setX(x);
        component.setY(y);
        float partialTicks = (Minecraft.getMinecraft() != null) ? Minecraft.getMinecraft().getRenderPartialTicks() : 0.0f;
        component.render(gfx, mouseX, mouseY, partialTicks);
    }

    protected static int clampTooltipX(int mouseX, int width, int screenWidth) {
        int x = mouseX + UIConstants.TOOLTIP_OFFSET_X;
        if (x + width > screenWidth) x -= UIConstants.TOOLTIP_FLIP_MARGIN + width;
        return Math.max(UIConstants.TOOLTIP_MIN_X, x);
    }

    protected static int clampTooltipY(int mouseY, int height, int screenHeight) {
        int y = mouseY - UIConstants.TOOLTIP_OFFSET_Y;
        if (y + height + UIConstants.TOOLTIP_BOTTOM_MARGIN > screenHeight) y = screenHeight - height - UIConstants.TOOLTIP_BOTTOM_MARGIN;
        return Math.max(0, y);
    }

    protected static int brightenColor(int color, float amount) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.min(255, (int) (((color >>> 16) & 0xFF) + (255 - ((color >>> 16) & 0xFF)) * amount));
        int g = Math.min(255, (int) (((color >>> 8) & 0xFF) + (255 - ((color >>> 8) & 0xFF)) * amount));
        int b = Math.min(255, (int) ((color & 0xFF) + (255 - (color & 0xFF)) * amount));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    protected static int lerpColor(int c1, int c2, float t) {
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >>> 16) & 0xFF) + (((c2 >>> 16) & 0xFF) - ((c1 >>> 16) & 0xFF)) * t);
        int g = (int) (((c1 >>> 8) & 0xFF) + (((c2 >>> 8) & 0xFF) - ((c1 >>> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
