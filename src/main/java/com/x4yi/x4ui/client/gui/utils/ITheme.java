package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiProgressBar;
import com.x4yi.x4ui.impl.client.font.VanillaFont;

import java.util.List;

public interface ITheme {
    int getTooltipBackgroundColor();
    int getTooltipBorderColor();
    int getTooltipTextColor();
    int getTooltipPadding();
    int getTooltipGap();
    int getPrimaryColor();
    int getSecondaryColor();
    int getBackgroundColor();
    int getTextColor();
    int getDisabledTextColor();
    int getButtonBackgroundColor();
    int getButtonHoverColor();
    int getButtonDisabledColor();
    int getButtonPrimaryColor();
    int getButtonSecondaryColor();
    int getButtonSuccessColor();
    int getButtonDangerColor();
    int getCardBackgroundColor();
    int getCardBorderColor();
    int getScrollbarTrackColor();
    int getScrollbarThumbColor();
    int getScrollbarThumbHoverColor();
    int getSliderTrackColor();
    int getSliderFillColor();
    int getSliderHandleColor();
    int getSliderHandleHoverColor();
    int getTextInputBackgroundColor();
    int getTextInputBorderColor();
    int getTextInputFocusedBorderColor();
    default int getTextInputTextColor() { return getTextColor(); }
    int getToggleOnColor();
    int getToggleOffColor();

    default boolean hasPanelTextShadow() { return true; }

    default IFont getFont() { return VanillaFont.INSTANCE; }
    default IFont getTitleFont() { return getFont(); }
    default IFont getCodeFont() { return getFont(); }

    void drawTooltip(IGraphics gfx, List<String> textLines, int mouseX, int mouseY, int screenWidth, int screenHeight);
    void drawTooltipComponent(IGraphics gfx, GuiComponent component, int mouseX, int mouseY, int screenWidth, int screenHeight);

    default void drawScreenBackground(IGraphics gfx, int width, int height, ScreenBackdrop backdrop, int customDimColor) {
        DefaultTheme.paintScreenBackground(this, gfx, width, height, backdrop, customDimColor);
    }

    default void drawPanel(IGraphics gfx, int x, int y, int width, int height, int backgroundColor, int borderColor,
                           int borderWidth, int borderSides, CornerRadii cornerRadii, boolean themedCard) {
        DefaultTheme.paintPanel(this, gfx, x, y, width, height, backgroundColor, borderColor, borderWidth, borderSides, cornerRadii, themedCard);
    }

    default void drawButton(IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                            boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        DefaultTheme.paintButton(this, gfx, x, y, width, height, text, variant, enabled, hovered, selected, hoverLerp);
    }

    default void drawSlider(IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                            boolean enabled, boolean hovered, boolean dragging, String label) {
        DefaultTheme.paintSlider(this, gfx, x, y, width, height, percentage, horizontal, enabled, hovered, dragging, label);
    }

    default void drawTextInput(IGraphics gfx, int x, int y, int width, int height, String text, String placeholder,
                               int lineScrollOffset, int cursorPosition, int selectionEnd, boolean focused, boolean cursorVisible) {
        DefaultTheme.paintTextInput(this, gfx, x, y, width, height, text, placeholder, lineScrollOffset, cursorPosition, selectionEnd, focused, cursorVisible);
    }

    default void drawToggle(IGraphics gfx, int x, int y, int width, int height, String label, boolean state,
                            float animationLerp, boolean enabled, boolean hovered) {
        DefaultTheme.paintToggle(this, gfx, x, y, width, height, label, state, animationLerp, enabled, hovered);
    }

    default void drawSlot(IGraphics gfx, int x, int y, int width, int height) {
        DefaultTheme.paintSlot(this, gfx, x, y, width, height);
    }

    default void drawScrollbar(IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                               int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        DefaultTheme.paintScrollbar(this, gfx, trackX, trackY, trackWidth, trackHeight, thumbY, thumbHeight, hovered, dragging);
    }

    default void drawProgressBar(IGraphics gfx, int x, int y, int width, int height, float progress,
                                 GuiProgressBar.Direction direction, int customBgColor, int customFillColor) {
        DefaultTheme.paintProgressBar(this, gfx, x, y, width, height, progress, direction, customBgColor, customFillColor);
    }
}
