package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.input.KeyCodes;
import com.x4yi.x4ui.client.gui.utils.ITheme;
import com.x4yi.x4ui.common.State;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class GuiDropdown<T> extends GuiComponent implements FocusManager.PortalPopup {
    private static final int DEFAULT_WIDTH = 140;
    private static final int DEFAULT_HEIGHT = 22;
    private static final int DEFAULT_ITEM_HEIGHT = 15;
    private static final int DEFAULT_MAX_VISIBLE = 5;
    private static final int TEXT_PAD_X = 4;
    private static final int HEADER_TEXT_RIGHT_MARGIN = 18;
    private static final int ITEM_TEXT_RIGHT_MARGIN = 10;
    private static final int CHEVRON_RIGHT_INSET = 10;
    private static final int SCROLLBAR_WIDTH = 2;
    private static final int SCROLLBAR_RIGHT_INSET = 3;
    private static final int MIN_THUMB_HEIGHT = 6;
    private static final int FALLBACK_SCREEN_HEIGHT = 10000;

    protected State<T> state;
    protected List<T> options;
    protected boolean open = false;
    protected int itemHeight = DEFAULT_ITEM_HEIGHT;
    protected int maxVisibleItems = DEFAULT_MAX_VISIBLE;
    protected int scrollOffset = 0;
    protected int highlightedIndex = -1;
    protected int bgColor = 0;
    protected int borderColor = 0;
    protected int textColor = 0;
    protected int hoverColor = 0;
    protected Function<T, String> labelProvider = null;

    public GuiDropdown(int x, int y, int width, int height, State<T> state, List<T> options) {
        super(x, y, width, height);
        this.state = state;
        this.options = options != null ? new ArrayList<>(options) : new ArrayList<>();
    }

    public static <T> GuiDropdown<T> of(State<T> state, List<T> options) {
        GuiDropdown<T> dd = new GuiDropdown<>(0, 0, DEFAULT_WIDTH, DEFAULT_HEIGHT, state, options);
        dd.withPercentWidth(1.0f);
        return dd;
    }

    public void setOptions(List<T> options) {
        this.options = options != null ? new ArrayList<>(options) : new ArrayList<>();
        this.scrollOffset = 0;
        if (this.options.isEmpty()) {
            this.highlightedIndex = -1;
            if (open) setOpen(false);
        } else if (open) {
            this.highlightedIndex = findSelectedIndex();
            ensureHighlightedVisible();
        } else {
            this.highlightedIndex = -1;
        }
    }

    public int getMaxVisibleItems() { return maxVisibleItems; }
    public void setMaxVisibleItems(int maxVisibleItems) { this.maxVisibleItems = Math.max(1, maxVisibleItems); }
    public GuiDropdown<T> withLabelProvider(Function<T, String> labelProvider) { this.labelProvider = labelProvider; return this; }
    public boolean isOpen() { return open; }

    protected String formatOption(T option) {
        if (option == null) return "";
        if (labelProvider != null) {
            String formatted = labelProvider.apply(option);
            return formatted != null ? formatted : "";
        }
        return option.toString();
    }

    public void setOpen(boolean open) {
        if (open && (options.isEmpty() || !enabled || !isEffectivelyVisible())) {
            open = false;
        }
        if (this.open != open) {
            this.open = open;
            if (open) {
                this.highlightedIndex = findSelectedIndex();
                ensureHighlightedVisible();
                getFocusManager().registerPortal(this);
                this.requestFocus();
            } else {
                this.scrollOffset = 0;
                this.highlightedIndex = -1;
                getFocusManager().unregisterPortal(this);
                if (isFocused()) this.clearFocus();
            }
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled && open) setOpen(false);
    }

    @Override
    protected void onAttached(GuiComponent parent) {
        super.onAttached(parent);
        if (open) {
            getFocusManager().registerPortal(this);
        }
    }

    @Override
    protected void onFocusLost() {
        if (open) {
            open = false;
            scrollOffset = 0;
            highlightedIndex = -1;
            getFocusManager().unregisterPortal(this);
        }
    }

    @Override
    protected void onDestroy() {
        setOpen(false);
        super.onDestroy();
    }

    private int findSelectedIndex() {
        if (state == null || options.isEmpty()) return -1;
        T current = state.get();
        for (int i = 0; i < options.size(); i++) {
            T opt = options.get(i);
            if (current == null ? opt == null : current.equals(opt)) return i;
        }
        return 0;
    }

    private int safeItemHeight() { return Math.max(1, itemHeight); }
    protected int getPopupHeight() { return Math.min(options.size(), maxVisibleItems) * safeItemHeight(); }

    protected boolean opensUpward() {
        int listHeight = getPopupHeight();
        int absY = getAbsoluteY();
        Minecraft client = Minecraft.getMinecraft();
        int screenHeight = (client != null && client.currentScreen != null) ? client.currentScreen.height : FALLBACK_SCREEN_HEIGHT;
        return (absY + height + listHeight > screenHeight) && (absY - listHeight >= 0);
    }

    protected int getPopupY() {
        int absY = getAbsoluteY();
        return opensUpward() ? (absY - getPopupHeight()) : (absY + height);
    }

    @Override
    protected void onEffectiveVisibilityChanged(boolean effectivelyVisible) {
        super.onEffectiveVisibilityChanged(effectivelyVisible);
        if (!effectivelyVisible && open) setOpen(false);
    }

    @Override public boolean isPortalOpen() { return isEffectivelyVisible() && enabled && open && !options.isEmpty(); }

    @Override
    public boolean containsPortal(int mouseX, int mouseY) {
        if (!isPortalOpen()) return false;
        int absX = getAbsoluteX();
        int popupY = getPopupY();
        int listHeight = getPopupHeight();
        return mouseX >= absX && mouseX < absX + width && mouseY >= popupY && mouseY < popupY + listHeight;
    }

    @Override
    public void renderPortal(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (!isPortalOpen()) return;
        IFont prevFont = gfx.getFont();
        gfx.setFont(getFont());
        try {
            drawPopup(gfx, mouseX, mouseY);
        } finally {
            gfx.setFont(prevFont);
        }
    }

    @Override
    public boolean onPortalClick(int mouseX, int mouseY, int mouseButton) {
        if (!isPortalOpen() || mouseButton != 0 || !containsPortal(mouseX, mouseY)) return false;
        int popupY = getPopupY();
        int visibleCount = Math.min(options.size() - scrollOffset, maxVisibleItems);
        int relIdx = (mouseY - popupY) / safeItemHeight();
        if (relIdx >= 0 && relIdx < visibleCount) {
            int clickedIndex = scrollOffset + relIdx;
            if (clickedIndex >= 0 && clickedIndex < options.size()) {
                if (state != null) state.set(options.get(clickedIndex));
                setOpen(false);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onPortalScroll(int mouseX, int mouseY, int wheel) {
        if (!isPortalOpen() || options.size() <= maxVisibleItems || !containsPortal(mouseX, mouseY)) return false;
        int maxOffset = options.size() - maxVisibleItems;
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset + (wheel > 0 ? -1 : 1)));
        return true;
    }

    private int resolveBgColor() { return bgColor != 0 ? bgColor : getTheme().getTextInputBackgroundColor(); }
    private int resolveBorderColor() { return borderColor != 0 ? borderColor : getTheme().getTextInputBorderColor(); }
    private int resolveTextColor() { return textColor != 0 ? textColor : getTheme().getTextInputTextColor(); }
    private int resolveHoverColor() { return hoverColor != 0 ? hoverColor : getTheme().getButtonHoverColor(); }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        int txt = resolveTextColor();
        gfx.drawRect(absX, absY, width, height, resolveBgColor());
        gfx.drawBorder(absX, absY, width, height, 1, resolveBorderColor());
        String currentText = formatOption(state != null ? state.get() : null);
        String trimmed = getFont().trimStringToWidth(currentText, Math.max(0, width - HEADER_TEXT_RIGHT_MARGIN));
        gfx.drawString(trimmed, absX + TEXT_PAD_X, absY + (height - gfx.getFontHeight()) / 2.0f, txt, false);
        drawChevron(gfx, absX + width - CHEVRON_RIGHT_INSET, absY + height / 2, open && !opensUpward(), txt);
    }

    private static void drawChevron(IGraphics gfx, int cx, int cy, boolean up, int color) {
        if (up) {
            gfx.drawRect(cx, cy - 1, 1, 1, color);
            gfx.drawRect(cx - 1, cy, 3, 1, color);
            gfx.drawRect(cx - 2, cy + 1, 5, 1, color);
        } else {
            gfx.drawRect(cx - 2, cy - 1, 5, 1, color);
            gfx.drawRect(cx - 1, cy, 3, 1, color);
            gfx.drawRect(cx, cy + 1, 1, 1, color);
        }
    }

    protected void drawPopup(IGraphics gfx, int mouseX, int mouseY) {
        int absX = getAbsoluteX();
        int popupY = getPopupY();
        int listHeight = getPopupHeight();
        int ih = safeItemHeight();
        int txt = resolveTextColor();
        int hover = resolveHoverColor();
        gfx.drawRect(absX, popupY, width, listHeight, resolveBgColor());
        gfx.drawBorder(absX, popupY, width, listHeight, 1, resolveBorderColor());
        int fontHeight = gfx.getFontHeight();
        int maxItemW = Math.max(0, width - ITEM_TEXT_RIGHT_MARGIN);
        int visibleCount = Math.min(options.size() - scrollOffset, maxVisibleItems);
        for (int i = 0; i < visibleCount; i++) {
            int optIdx = scrollOffset + i;
            if (optIdx >= options.size()) break;
            int itemY = popupY + i * ih;
            boolean hovered = mouseX >= absX && mouseX < absX + width && mouseY >= itemY && mouseY < itemY + ih;
            if (hovered || optIdx == highlightedIndex) gfx.drawRect(absX + 1, itemY, width - 2, ih, hover);
            gfx.drawString(getFont().trimStringToWidth(formatOption(options.get(optIdx)), maxItemW),
                    absX + TEXT_PAD_X, itemY + (ih - fontHeight) / 2.0f, txt, false);
        }
        if (options.size() > maxVisibleItems) {
            int maxOffset = options.size() - maxVisibleItems;
            int thumbHeight = Math.max(MIN_THUMB_HEIGHT, (int) ((float) maxVisibleItems / options.size() * listHeight));
            int thumbY = popupY + (int) ((float) scrollOffset / maxOffset * (listHeight - thumbHeight));
            gfx.drawRect(absX + width - SCROLLBAR_RIGHT_INSET, thumbY, SCROLLBAR_WIDTH, thumbHeight, getTheme().getPrimaryColor());
        }
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (mouseButton == 0 && open && onPortalClick(mouseX, mouseY, mouseButton)) return true;
        if (mouseButton == 0 && super.isMouseOver(mouseX, mouseY)) {
            setOpen(!open);
            return true;
        }
        if (open) setOpen(false);
        return super.onMouseClick(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean onMouseScroll(int mouseX, int mouseY, int wheel) {
        if (onPortalScroll(mouseX, mouseY, wheel)) return true;
        return super.onMouseScroll(mouseX, mouseY, wheel);
    }

    @Override
    public boolean onKeyPress(char typedChar, int keyCode) {
        if (!visible || !enabled || !open) return super.onKeyPress(typedChar, keyCode);
        if (keyCode == KeyCodes.ESCAPE) { setOpen(false); return true; }
        if (options.isEmpty()) return false;
        if (keyCode == KeyCodes.UP) {
            highlightedIndex = (highlightedIndex <= 0) ? options.size() - 1 : highlightedIndex - 1;
            ensureHighlightedVisible();
            return true;
        }
        if (keyCode == KeyCodes.DOWN) {
            highlightedIndex = (highlightedIndex < 0 || highlightedIndex >= options.size() - 1) ? 0 : highlightedIndex + 1;
            ensureHighlightedVisible();
            return true;
        }
        if (keyCode == KeyCodes.ENTER || keyCode == KeyCodes.NUMPAD_ENTER) {
            if (highlightedIndex >= 0 && highlightedIndex < options.size() && state != null) {
                state.set(options.get(highlightedIndex));
            }
            setOpen(false);
            return true;
        }
        return super.onKeyPress(typedChar, keyCode);
    }

    private void ensureHighlightedVisible() {
        if (highlightedIndex < 0) return;
        if (highlightedIndex < scrollOffset) scrollOffset = highlightedIndex;
        else if (highlightedIndex >= scrollOffset + maxVisibleItems) scrollOffset = Math.max(0, highlightedIndex - maxVisibleItems + 1);
    }
}
