package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.animation.GuiAnimator;
import com.x4yi.x4ui.client.gui.component.layout.ILayoutManager;
import com.x4yi.x4ui.client.gui.utils.ITheme;
import com.x4yi.x4ui.client.gui.utils.Insets;
import com.x4yi.x4ui.client.gui.utils.ThemeRegistry;
import com.x4yi.x4ui.common.State;
import com.x4yi.x4ui.impl.client.font.FontRegistry;
import com.x4yi.x4ui.impl.client.font.VanillaFont;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

@SideOnly(Side.CLIENT)
public abstract class GuiComponent {
    public static final float DEFAULT_SCROLL_FOCUS_TIMEOUT = FocusManager.DEFAULT_SCROLL_FOCUS_TIMEOUT;
    protected static final Comparator<GuiComponent> LAYER_COMPARATOR = Comparator.comparingInt(GuiComponent::getLayer);

    protected final Minecraft mc = Minecraft.getMinecraft();
    protected GuiComponent parent;
    protected final List<GuiComponent> children = new ArrayList<>();
    protected final List<GuiComponent> renderChildren = new ArrayList<>();
    private final List<Runnable> unbinders = new ArrayList<>();
    private final LayoutProps layout;
    private FocusManager focusManager = null;

    protected int x;
    protected int y;
    private int cachedAbsX;
    private int cachedAbsY;
    private boolean absDirty = true;
    protected int width;
    protected int height;
    protected boolean visible = true;
    protected boolean enabled = true;
    protected boolean needsLayout = true;
    protected boolean needsRenderSort = true;
    private boolean layingOut = false;
    private volatile boolean destroyed = false;
    protected int layer = 0;
    protected String tooltipText = null;
    protected GuiComponent tooltipComponent = null;
    protected ILayoutManager layoutManager = null;
    protected ITheme theme = null;
    protected IFont font = null;

    public GuiComponent(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.layout = new LayoutProps(this.width, this.height);
    }

    public FocusManager getFocusManager() {
        GuiComponent root = getRoot();
        if (root.focusManager == null) {
            root.focusManager = new FocusManager();
        }
        return root.focusManager;
    }

    public GuiComponent getRoot() {
        GuiComponent current = this;
        while (current.parent != null) current = current.parent;
        return current;
    }

    public void beginLayoutPass() { this.layingOut = true; }
    public void endLayoutPass() { this.layingOut = false; }
    public boolean isLayingOut() { return layingOut; }
    public boolean isDestroyed() { return destroyed; }

    public String getTooltipText() { return tooltipText; }
    public void setTooltip(String tooltipText) { this.tooltipText = tooltipText; }
    public GuiComponent getTooltipComponent() { return tooltipComponent; }
    public void setTooltipComponent(GuiComponent tooltipComponent) { this.tooltipComponent = tooltipComponent; }
    public ILayoutManager getLayoutManager() { return layoutManager; }
    public void setLayoutManager(ILayoutManager layoutManager) { this.layoutManager = layoutManager; requestLayout(); }
    public void setTheme(ITheme theme) { this.theme = theme; requestRender(); }
    public ITheme getTheme() {
        if (this.theme != null) return this.theme;
        if (this.parent != null) return this.parent.getTheme();
        return ThemeRegistry.getCurrentTheme();
    }
    public GuiComponent withFont(IFont font) { setFont(font); return this; }
    public GuiComponent withFont(String fontName) { setFont(FontRegistry.INSTANCE.get(fontName)); return this; }
    public void setFont(IFont font) { this.font = font; requestRender(); }
    public IFont getFont() {
        if (this.font != null) return this.font;
        if (this.parent != null) return this.parent.getFont();
        ITheme t = getTheme();
        return t != null ? t.getFont() : VanillaFont.INSTANCE;
    }

    public int getLayer() { return layer; }
    public void setLayer(int layer) {
        if (this.layer != layer) {
            this.layer = layer;
            if (parent != null) parent.requestRender();
        }
    }
    public void requestLayout() { if (!layingOut) this.needsLayout = true; }
    public void requestRender() { this.needsRenderSort = true; }
    public void markDirty() { requestLayout(); requestRender(); }

    public void requestFocus() { getFocusManager().requestFocus(this); }
    public void clearFocus() { getFocusManager().clearFocus(this); }
    public boolean isFocused() { return getFocusManager().focusedComponent == this; }
    public boolean wantsKeyRepeat() { return false; }
    protected void onFocusGained() {}
    protected void onFocusLost() {}
    public void requestScrollFocus(GuiComponent component) { getFocusManager().requestScrollFocus(component); }
    public void clearScrollFocus() { getFocusManager().clearScrollFocus(); }
    public GuiComponent getScrollFocusedComponent() { return getFocusManager().scrollFocusedComponent; }
    public boolean hasScrollFocus() { return getFocusManager().scrollFocusedComponent == this; }
    protected void captureDrag() { getFocusManager().captureDrag(this); }
    protected void releaseDrag() { getFocusManager().releaseDrag(this); }

    protected void onAttached(GuiComponent parent) {}
    protected void onDetached() {}
    public <T extends GuiComponent> T add(T child) { if (child != null) addChild(child); return child; }
    public <T extends GuiComponent> T add(T child, Consumer<T> config) {
        if (child != null) {
            if (config != null) config.accept(child);
            addChild(child);
        }
        return child;
    }
    public void addChild(GuiComponent child) {
        if (child == null || child == this || isAncestorOf(child, this)) return;
        if (child.parent != null) {
            child.parent.children.remove(child);
            child.parent.markDirty();
        }
        child.setParent(this);
        children.add(child);
        child.onAttached(this);
        markDirty();
    }
    private static boolean isAncestorOf(GuiComponent candidateAncestor, GuiComponent node) {
        GuiComponent cur = node;
        while (cur != null) {
            if (cur == candidateAncestor) return true;
            cur = cur.parent;
        }
        return false;
    }
    public void removeChild(GuiComponent child) {
        if (child != null && children.remove(child)) {
            renderChildren.remove(child);
            getFocusManager().clearDangling(child);
            child.destroy();
            child.onDetached();
            child.setParent(null);
            markDirty();
        }
    }
    public void clearChildren() {
        FocusManager fm = getFocusManager();
        for (GuiComponent child : children) {
            fm.clearDangling(child);
            child.destroy();
            child.onDetached();
            child.setParent(null);
        }
        children.clear();
        renderChildren.clear();
        markDirty();
    }
    public List<GuiComponent> getChildren() { return children; }
    public void setParent(GuiComponent parent) { this.parent = parent; invalidateAbs(); }
    public GuiComponent getParent() { return parent; }

    protected void invalidateAbs() {
        if (!absDirty) {
            absDirty = true;
            for (GuiComponent child : children) child.invalidateAbs();
        }
    }
    public int getAbsoluteX() {
        if (absDirty) {
            cachedAbsX = parent == null ? x : parent.getAbsoluteX() + x;
            cachedAbsY = parent == null ? y : parent.getAbsoluteY() + y;
            absDirty = false;
        }
        return cachedAbsX;
    }
    public int getAbsoluteY() {
        if (absDirty) {
            cachedAbsX = parent == null ? x : parent.getAbsoluteX() + x;
            cachedAbsY = parent == null ? y : parent.getAbsoluteY() + y;
            absDirty = false;
        }
        return cachedAbsY;
    }

    public void update(float deltaTime) {
        if (!visible) return;
        applyPercentConstraints();
        if (this.parent == null && this.focusManager != null) {
            this.focusManager.tick(deltaTime);
        }
        if (needsLayout && layoutManager != null) {
            runLayoutPass();
        }
        for (int i = 0; i < children.size(); i++) {
            children.get(i).update(deltaTime);
        }
        if (needsLayout && layoutManager != null) {
            runLayoutPass();
        }
    }

    private void runLayoutPass() {
        beginLayoutPass();
        try {
            layoutManager.layout(this, children);
        } finally {
            endLayoutPass();
            needsLayout = false;
        }
    }

    private void applyPercentConstraints() {
        if (parent == null) return;
        Insets parentPad = parent.getPadding();
        if (layout.percentWidth >= 0.0f) {
            int availW = Math.max(0, parent.getWidth() - parentPad.left - parentPad.right - layout.margin.left - layout.margin.right);
            int pw = clampWidth(Math.max(0, (int) (availW * layout.percentWidth)));
            boolean flexControlled = (layout.flexGrow > 0.0f || layout.flexShrink > 0.0f);
            if (layout.baseWidth != pw) {
                layout.baseWidth = pw;
                if (!flexControlled && this.width != pw) applyLayoutWidth(pw);
                else if (flexControlled) parent.requestLayout();
            } else if (!flexControlled && this.width != pw) {
                applyLayoutWidth(pw);
            }
        }
        if (layout.percentHeight >= 0.0f) {
            int availH = Math.max(0, parent.getHeight() - parentPad.top - parentPad.bottom - layout.margin.top - layout.margin.bottom);
            int ph = clampHeight(Math.max(0, (int) (availH * layout.percentHeight)));
            boolean flexControlled = (layout.flexGrow > 0.0f || layout.flexShrink > 0.0f);
            if (layout.baseHeight != ph) {
                layout.baseHeight = ph;
                if (!flexControlled && this.height != ph) applyLayoutHeight(ph);
                else if (flexControlled) parent.requestLayout();
            } else if (!flexControlled && this.height != ph) {
                applyLayoutHeight(ph);
            }
        }
        if (layout.percentX >= 0.0f) {
            int px = (int) (parent.getWidth() * layout.percentX);
            if (this.x != px) setX(px);
        }
        if (layout.percentY >= 0.0f) {
            int py = (int) (parent.getHeight() * layout.percentY);
            if (this.y != py) setY(py);
        }
    }

    public void destroy() {
        destroyed = true;
        onDestroy();
        GuiAnimator.cancel(this);
        for (Runnable unbinder : unbinders) unbinder.run();
        unbinders.clear();
        for (GuiComponent child : children) child.destroy();
    }
    protected void onDestroy() {}
    public void addUnbinder(Runnable unbinder) { if (unbinder != null) this.unbinders.add(unbinder); }
    public <T, R> State<R> mapState(State<T> source, Function<T, R> mapper) {
        State<R> mapped = source.map(mapper);
        addUnbinder(mapped::dispose);
        return mapped;
    }
    public <T> void bindState(State<T> state, Consumer<T> onChange) {
        if (state == null || onChange == null) return;
        Consumer<T> listener = value -> {
            if (destroyed) return;
            Minecraft client = Minecraft.getMinecraft();
            if (client == null || client.isCallingFromMinecraftThread()) {
                if (!destroyed) onChange.accept(value);
            } else {
                client.addScheduledTask(() -> {
                    if (!destroyed) onChange.accept(value);
                });
            }
        };
        state.addListener(listener);
        unbinders.add(() -> state.removeListener(listener));
        listener.accept(state.get());
    }

    protected boolean isClippedBy(IGraphics gfx) { return gfx.isClipped(getAbsoluteX(), getAbsoluteY(), width, height); }
    public void render(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (!visible || isClippedBy(gfx)) return;
        IFont prevFont = null;
        if (this.font != null) {
            prevFont = gfx.getFont();
            gfx.setFont(this.font);
        }
        try {
            renderSelf(gfx, mouseX, mouseY, partialTicks);
            renderChildren(gfx, mouseX, mouseY, partialTicks);
            if (this.parent == null && this.focusManager != null) {
                this.focusManager.renderPortals(gfx, mouseX, mouseY, partialTicks);
            }
        } finally {
            if (this.font != null) gfx.setFont(prevFont);
        }
    }
    protected abstract void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks);
    protected void ensureRenderChildren() {
        if (needsRenderSort) {
            renderChildren.clear();
            renderChildren.addAll(children);
            boolean needsSort = false;
            int n = renderChildren.size();
            if (n > 1) {
                int firstLayer = renderChildren.get(0).layer;
                for (int i = 1; i < n; i++) {
                    if (renderChildren.get(i).layer != firstLayer) {
                        needsSort = true;
                        break;
                    }
                }
            }
            if (needsSort) {
                renderChildren.sort(LAYER_COMPARATOR);
            }
            needsRenderSort = false;
        }
    }
    protected void renderChildren(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        ensureRenderChildren();
        for (int i = 0; i < renderChildren.size(); i++) {
            renderChildren.get(i).render(gfx, mouseX, mouseY, partialTicks);
        }
    }

    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        ensureRenderChildren();
        if (this.parent == null && this.focusManager != null) {
            if (this.focusManager.dispatchPortalClick(mouseX, mouseY, mouseButton)) {
                return true;
            }
            GuiComponent hovered = getHoveredComponent(mouseX, mouseY);
            if (this.focusManager.focusedComponent != null && hovered != this.focusManager.focusedComponent) {
                this.focusManager.clearFocus(this.focusManager.focusedComponent);
            }
        }
        return dispatchChildrenMouseClick(mouseX, mouseY, mouseButton);
    }
    protected boolean dispatchChildrenMouseClick(int mouseX, int mouseY, int mouseButton) {
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            if (renderChildren.get(i).onMouseClick(mouseX, mouseY, mouseButton)) return true;
        }
        return false;
    }
    public boolean onMouseRelease(int mouseX, int mouseY, int state) {
        if (!visible || !enabled) return false;
        GuiComponent captured = null;
        if (this.parent == null && this.focusManager != null && this.focusManager.capturedDragComponent != null) {
            captured = this.focusManager.capturedDragComponent;
            this.focusManager.capturedDragComponent = null;
            if (captured != this && captured.onMouseRelease(mouseX, mouseY, state)) return true;
        }
        ensureRenderChildren();
        return dispatchChildrenMouseRelease(mouseX, mouseY, state, captured);
    }
    protected boolean dispatchChildrenMouseRelease(int mouseX, int mouseY, int state, GuiComponent skip) {
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            GuiComponent child = renderChildren.get(i);
            if (child == skip) continue;
            if (child.onMouseRelease(mouseX, mouseY, state)) return true;
        }
        return false;
    }
    public boolean onMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (!visible || !enabled) return false;
        if (this.parent == null && this.focusManager != null && this.focusManager.capturedDragComponent != null
                && this.focusManager.capturedDragComponent != this) {
            return this.focusManager.capturedDragComponent.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        }
        ensureRenderChildren();
        return dispatchChildrenMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }
    protected boolean dispatchChildrenMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            if (renderChildren.get(i).onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick)) return true;
        }
        return false;
    }
    public boolean onKeyPress(char typedChar, int keyCode) {
        if (!visible || !enabled) return false;
        if (this.parent == null && this.focusManager != null && this.focusManager.focusedComponent != null
                && this.focusManager.focusedComponent != this) {
            return this.focusManager.focusedComponent.onKeyPress(typedChar, keyCode);
        }
        ensureRenderChildren();
        return dispatchChildrenKeyPress(typedChar, keyCode);
    }
    protected boolean dispatchChildrenKeyPress(char typedChar, int keyCode) {
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            if (renderChildren.get(i).onKeyPress(typedChar, keyCode)) return true;
        }
        return false;
    }
    public boolean onMouseScroll(int mouseX, int mouseY, int wheel) {
        if (!visible || !enabled) return false;
        GuiComponent sf = null;
        if (this.parent == null && this.focusManager != null) {
            if (this.focusManager.dispatchPortalScroll(mouseX, mouseY, wheel)) return true;
            sf = this.focusManager.scrollFocusedComponent;
            if (sf != null && sf != this) {
                if (sf.isVisible() && sf.isEnabled() && sf.contains(mouseX, mouseY)) {
                    this.focusManager.scrollFocusTimer = DEFAULT_SCROLL_FOCUS_TIMEOUT;
                    if (sf.onMouseScroll(mouseX, mouseY, wheel)) return true;
                } else {
                    this.focusManager.clearScrollFocus();
                    sf = null;
                }
            }
        }
        ensureRenderChildren();
        return dispatchChildrenMouseScroll(mouseX, mouseY, wheel, sf);
    }
    protected boolean dispatchChildrenMouseScroll(int mouseX, int mouseY, int wheel, GuiComponent skip) {
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            GuiComponent child = renderChildren.get(i);
            if (child == skip) continue;
            if (child.onMouseScroll(mouseX, mouseY, wheel)) return true;
        }
        return false;
    }
    public void handleMouseInput() throws IOException {
        for (int i = 0; i < children.size(); i++) children.get(i).handleMouseInput();
    }
    public GuiComponent getHoveredComponent(int mouseX, int mouseY) {
        if (!visible || !isMouseOver(mouseX, mouseY)) return null;
        ensureRenderChildren();
        for (int i = renderChildren.size() - 1; i >= 0; i--) {
            GuiComponent hovered = renderChildren.get(i).getHoveredComponent(mouseX, mouseY);
            if (hovered != null) return hovered;
        }
        return this;
    }
    public GuiComponent getTooltipSource(int mouseX, int mouseY) {
        GuiComponent current = getHoveredComponent(mouseX, mouseY);
        while (current != null && current.getTooltipText() == null && current.getTooltipComponent() == null) {
            current = current.getParent();
        }
        return current;
    }
    public boolean contains(int mouseX, int mouseY) { return isMouseOver(mouseX, mouseY); }
    protected boolean isMouseOver(int mouseX, int mouseY) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        return mouseX >= absX && mouseX < absX + width && mouseY >= absY && mouseY < absY + height;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public Insets getPadding() { return layout.padding; }
    public Insets getMargin() { return layout.margin; }
    protected void onBoundsChanged() {}
    public int clampWidth(int w) { return layout.clampWidth(w); }
    public int clampHeight(int h) { return layout.clampHeight(h); }
    public void applyLayoutWidth(int w) {
        int clamped = clampWidth(w);
        if (this.width != clamped) {
            this.width = clamped;
            requestLayout();
            onBoundsChanged();
            if (parent != null && !parent.isLayingOut()) parent.requestLayout();
        }
    }
    public void applyLayoutHeight(int h) {
        int clamped = clampHeight(h);
        if (this.height != clamped) {
            this.height = clamped;
            requestLayout();
            onBoundsChanged();
            if (parent != null && !parent.isLayingOut()) parent.requestLayout();
        }
    }
    public int getBaseWidth() { return layout.baseWidth; }
    public int getBaseHeight() { return layout.baseHeight; }
    public int getMinWidth() { return layout.minWidth; }
    public int getMaxWidth() { return layout.maxWidth; }
    public int getMinHeight() { return layout.minHeight; }
    public int getMaxHeight() { return layout.maxHeight; }
    public float getFlexGrow() { return layout.flexGrow; }
    public float getFlexShrink() { return layout.flexShrink; }
    public void setMinWidth(int minWidth) {
        layout.minWidth = Math.max(0, minWidth);
        if (layout.maxWidth < layout.minWidth) layout.maxWidth = layout.minWidth;
        setWidth(this.width);
    }
    public void setMaxWidth(int maxWidth) { layout.maxWidth = Math.max(layout.minWidth, maxWidth); setWidth(this.width); }
    public void setMinHeight(int minHeight) {
        layout.minHeight = Math.max(0, minHeight);
        if (layout.maxHeight < layout.minHeight) layout.maxHeight = layout.minHeight;
        setHeight(this.height);
    }
    public void setMaxHeight(int maxHeight) { layout.maxHeight = Math.max(layout.minHeight, maxHeight); setHeight(this.height); }
    public void setFlexGrow(float flexGrow) { layout.flexGrow = Math.max(0.0f, flexGrow); if (parent != null) parent.requestLayout(); }
    public void setFlexShrink(float flexShrink) { layout.flexShrink = Math.max(0.0f, flexShrink); if (parent != null) parent.requestLayout(); }
    public GuiComponent withMinWidth(int minWidth) { setMinWidth(minWidth); return this; }
    public GuiComponent withMaxWidth(int maxWidth) { setMaxWidth(maxWidth); return this; }
    public GuiComponent withMinHeight(int minHeight) { setMinHeight(minHeight); return this; }
    public GuiComponent withMaxHeight(int maxHeight) { setMaxHeight(maxHeight); return this; }
    public GuiComponent withMinSize(int minW, int minH) { setMinWidth(minW); setMinHeight(minH); return this; }
    public GuiComponent withMaxSize(int maxW, int maxH) { setMaxWidth(maxW); setMaxHeight(maxH); return this; }
    public GuiComponent withFlexGrow(float flexGrow) { setFlexGrow(flexGrow); return this; }
    public GuiComponent withFlexShrink(float flexShrink) { setFlexShrink(flexShrink); return this; }
    public GuiComponent withFlex(float grow, float shrink) { setFlexGrow(grow); setFlexShrink(shrink); return this; }
    public void setX(int x) { if (this.x != x) { this.x = x; invalidateAbs(); onBoundsChanged(); if (parent != null && !parent.isLayingOut()) parent.requestLayout(); } }
    public void setY(int y) { if (this.y != y) { this.y = y; invalidateAbs(); onBoundsChanged(); if (parent != null && !parent.isLayingOut()) parent.requestLayout(); } }
    public void setWidth(int width) {
        int clamped = clampWidth(width);
        layout.baseWidth = clamped;
        if (this.width != clamped) {
            this.width = clamped;
            requestLayout();
            onBoundsChanged();
            if (parent != null && !parent.isLayingOut()) parent.requestLayout();
        }
    }
    public void setHeight(int height) {
        int clamped = clampHeight(height);
        layout.baseHeight = clamped;
        if (this.height != clamped) {
            this.height = clamped;
            requestLayout();
            onBoundsChanged();
            if (parent != null && !parent.isLayingOut()) parent.requestLayout();
        }
    }
    public void setPadding(Insets padding) { layout.padding = padding != null ? padding : Insets.ZERO; requestLayout(); }
    public void setMargin(Insets margin) { layout.margin = margin != null ? margin : Insets.ZERO; if (parent != null) parent.requestLayout(); }
    public boolean isVisible() { return visible; }
    public boolean isEffectivelyVisible() {
        GuiComponent current = this;
        while (current != null) {
            if (!current.visible) return false;
            current = current.parent;
        }
        return true;
    }
    protected void onEffectiveVisibilityChanged(boolean effectivelyVisible) {
        for (GuiComponent child : children) {
            if (child.visible) child.onEffectiveVisibilityChanged(effectivelyVisible);
        }
    }
    public void setVisible(boolean visible) {
        if (this.visible != visible) {
            this.visible = visible;
            if (parent != null) parent.requestLayout();
            onEffectiveVisibilityChanged(isEffectivelyVisible());
        }
    }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public GuiComponent withPosition(int x, int y) { setX(x); setY(y); return this; }
    public GuiComponent withSize(int width, int height) { setWidth(width); setHeight(height); return this; }
    public GuiComponent withPadding(Insets padding) { setPadding(padding); return this; }
    public GuiComponent withPadding(int top, int right, int bottom, int left) { return withPadding(new Insets(top, right, bottom, left)); }
    public GuiComponent withMargin(Insets margin) { setMargin(margin); return this; }
    public GuiComponent withMargin(int top, int right, int bottom, int left) { return withMargin(new Insets(top, right, bottom, left)); }
    public float getPercentX() { return layout.percentX; }
    public float getPercentY() { return layout.percentY; }
    public float getPercentWidth() { return layout.percentWidth; }
    public float getPercentHeight() { return layout.percentHeight; }
    public void setPercentX(float percentX) { layout.percentX = percentX; if (parent != null) parent.requestLayout(); }
    public void setPercentY(float percentY) { layout.percentY = percentY; if (parent != null) parent.requestLayout(); }
    public void setPercentWidth(float percentWidth) { layout.percentWidth = percentWidth; requestLayout(); if (parent != null) parent.requestLayout(); }
    public void setPercentHeight(float percentHeight) { layout.percentHeight = percentHeight; requestLayout(); if (parent != null) parent.requestLayout(); }
    public GuiComponent withPercentPosition(float percentX, float percentY) { setPercentX(percentX); setPercentY(percentY); return this; }
    public GuiComponent withPercentWidth(float percentWidth) { setPercentWidth(percentWidth); return this; }
    public GuiComponent withPercentHeight(float percentHeight) { setPercentHeight(percentHeight); return this; }
    public GuiComponent withPercentSize(float percentWidth, float percentHeight) { setPercentWidth(percentWidth); setPercentHeight(percentHeight); return this; }
    public GuiComponent withVisible(boolean visible) { setVisible(visible); return this; }
    public GuiComponent withEnabled(boolean enabled) { setEnabled(enabled); return this; }
    public GuiComponent withTooltip(String tooltipText) { setTooltip(tooltipText); return this; }
    public GuiComponent withTooltip(GuiComponent tooltipComponent) { setTooltipComponent(tooltipComponent); return this; }
    public GuiComponent withTheme(ITheme theme) { setTheme(theme); return this; }
    public GuiComponent withLayer(int layer) { setLayer(layer); return this; }

    protected int lerpColor(int color1, int color2, float t) {
        int a = (int) (((color1 >> 24) & 0xFF) + (((color2 >> 24) & 0xFF) - ((color1 >> 24) & 0xFF)) * t);
        int r = (int) (((color1 >> 16) & 0xFF) + (((color2 >> 16) & 0xFF) - ((color1 >> 16) & 0xFF)) * t);
        int g = (int) (((color1 >> 8) & 0xFF) + (((color2 >> 8) & 0xFF) - ((color1 >> 8) & 0xFF)) * t);
        int b = (int) ((color1 & 0xFF) + ((color2 & 0xFF) - (color1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    protected float lerp(float a, float b, float t) { return a + (b - a) * t; }
}
