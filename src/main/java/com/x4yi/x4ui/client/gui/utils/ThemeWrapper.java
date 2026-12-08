package com.x4yi.x4ui.client.gui.utils;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.GuiButton;
import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiProgressBar;

import java.util.List;

public class ThemeWrapper implements ITheme {
    protected final ITheme delegate;

    public ThemeWrapper(ITheme delegate) {
        this.delegate = delegate != null ? delegate : DefaultTheme.INSTANCE;
    }

    public ITheme getDelegate() {
        return delegate;
    }

    @Override public int getTooltipBackgroundColor() { return delegate.getTooltipBackgroundColor(); }
    @Override public int getTooltipBorderColor() { return delegate.getTooltipBorderColor(); }
    @Override public int getTooltipTextColor() { return delegate.getTooltipTextColor(); }
    @Override public int getTooltipPadding() { return delegate.getTooltipPadding(); }
    @Override public int getTooltipGap() { return delegate.getTooltipGap(); }
    @Override public int getPrimaryColor() { return delegate.getPrimaryColor(); }
    @Override public int getSecondaryColor() { return delegate.getSecondaryColor(); }
    @Override public int getBackgroundColor() { return delegate.getBackgroundColor(); }
    @Override public int getTextColor() { return delegate.getTextColor(); }
    @Override public int getDisabledTextColor() { return delegate.getDisabledTextColor(); }
    @Override public int getButtonBackgroundColor() { return delegate.getButtonBackgroundColor(); }
    @Override public int getButtonHoverColor() { return delegate.getButtonHoverColor(); }
    @Override public int getButtonDisabledColor() { return delegate.getButtonDisabledColor(); }
    @Override public int getButtonPrimaryColor() { return delegate.getButtonPrimaryColor(); }
    @Override public int getButtonSecondaryColor() { return delegate.getButtonSecondaryColor(); }
    @Override public int getButtonSuccessColor() { return delegate.getButtonSuccessColor(); }
    @Override public int getButtonDangerColor() { return delegate.getButtonDangerColor(); }
    @Override public int getCardBackgroundColor() { return delegate.getCardBackgroundColor(); }
    @Override public int getCardBorderColor() { return delegate.getCardBorderColor(); }
    @Override public int getScrollbarTrackColor() { return delegate.getScrollbarTrackColor(); }
    @Override public int getScrollbarThumbColor() { return delegate.getScrollbarThumbColor(); }
    @Override public int getScrollbarThumbHoverColor() { return delegate.getScrollbarThumbHoverColor(); }
    @Override public int getSliderTrackColor() { return delegate.getSliderTrackColor(); }
    @Override public int getSliderFillColor() { return delegate.getSliderFillColor(); }
    @Override public int getSliderHandleColor() { return delegate.getSliderHandleColor(); }
    @Override public int getSliderHandleHoverColor() { return delegate.getSliderHandleHoverColor(); }
    @Override public int getTextInputBackgroundColor() { return delegate.getTextInputBackgroundColor(); }
    @Override public int getTextInputBorderColor() { return delegate.getTextInputBorderColor(); }
    @Override public int getTextInputFocusedBorderColor() { return delegate.getTextInputFocusedBorderColor(); }
    @Override public int getTextInputTextColor() { return delegate.getTextInputTextColor(); }
    @Override public int getToggleOnColor() { return delegate.getToggleOnColor(); }
    @Override public int getToggleOffColor() { return delegate.getToggleOffColor(); }
    @Override public boolean hasPanelTextShadow() { return delegate.hasPanelTextShadow(); }
    @Override public IFont getFont() { return delegate.getFont(); }
    @Override public IFont getTitleFont() { return delegate.getTitleFont(); }
    @Override public IFont getCodeFont() { return delegate.getCodeFont(); }

    @Override
    public void drawTooltip(IGraphics gfx, List<String> textLines, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        delegate.drawTooltip(gfx, textLines, mouseX, mouseY, screenWidth, screenHeight);
    }

    @Override
    public void drawTooltipComponent(IGraphics gfx, GuiComponent component, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        delegate.drawTooltipComponent(gfx, component, mouseX, mouseY, screenWidth, screenHeight);
    }

    @Override
    public void drawScreenBackground(IGraphics gfx, int width, int height, ScreenBackdrop backdrop, int customDimColor) {
        delegate.drawScreenBackground(gfx, width, height, backdrop, customDimColor);
    }

    @Override
    public void drawPanel(IGraphics gfx, int x, int y, int width, int height, int backgroundColor, int borderColor,
                          int borderWidth, int borderSides, CornerRadii cornerRadii, boolean themedCard) {
        delegate.drawPanel(gfx, x, y, width, height, backgroundColor, borderColor, borderWidth, borderSides, cornerRadii, themedCard);
    }

    @Override
    public void drawButton(IGraphics gfx, int x, int y, int width, int height, String text, GuiButton.Variant variant,
                           boolean enabled, boolean hovered, boolean selected, float hoverLerp) {
        delegate.drawButton(gfx, x, y, width, height, text, variant, enabled, hovered, selected, hoverLerp);
    }

    @Override
    public void drawSlider(IGraphics gfx, int x, int y, int width, int height, double percentage, boolean horizontal,
                           boolean enabled, boolean hovered, boolean dragging, String label) {
        delegate.drawSlider(gfx, x, y, width, height, percentage, horizontal, enabled, hovered, dragging, label);
    }

    @Override
    public void drawTextInput(IGraphics gfx, int x, int y, int width, int height, String text, String placeholder,
                              int lineScrollOffset, int cursorPosition, int selectionEnd, boolean focused, boolean cursorVisible) {
        delegate.drawTextInput(gfx, x, y, width, height, text, placeholder, lineScrollOffset, cursorPosition, selectionEnd, focused, cursorVisible);
    }

    @Override
    public void drawToggle(IGraphics gfx, int x, int y, int width, int height, String label, boolean state,
                           float animationLerp, boolean enabled, boolean hovered) {
        delegate.drawToggle(gfx, x, y, width, height, label, state, animationLerp, enabled, hovered);
    }

    @Override
    public void drawSlot(IGraphics gfx, int x, int y, int width, int height) {
        delegate.drawSlot(gfx, x, y, width, height);
    }

    @Override
    public void drawScrollbar(IGraphics gfx, int trackX, int trackY, int trackWidth, int trackHeight,
                              int thumbY, int thumbHeight, boolean hovered, boolean dragging) {
        delegate.drawScrollbar(gfx, trackX, trackY, trackWidth, trackHeight, thumbY, thumbHeight, hovered, dragging);
    }

    @Override
    public void drawProgressBar(IGraphics gfx, int x, int y, int width, int height, float progress,
                                GuiProgressBar.Direction direction, int customBgColor, int customFillColor) {
        delegate.drawProgressBar(gfx, x, y, width, height, progress, direction, customBgColor, customFillColor);
    }
}
