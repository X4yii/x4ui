package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.layout.DockSide;
import com.x4yi.x4ui.client.gui.utils.BorderSides;
import com.x4yi.x4ui.client.gui.utils.CornerRadii;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GuiUnionPanel extends GuiPanel {
    private static final DockSide[] ALL_SIDES = DockSide.values();

    public static final class WingEntry {
        public final DockSide side;
        public final GuiPanel wing;
        public final int offset;

        public WingEntry(DockSide side, GuiPanel wing, int offset) {
            this.side = side;
            this.wing = wing;
            this.offset = offset;
        }
    }

    private final List<WingEntry> wings = new ArrayList<>();
    private final List<int[]> scratchIntervals = new ArrayList<>(4);
    private final int[] scratchBounds = new int[4];

    public GuiUnionPanel(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public static GuiUnionPanel of(int width, int height) {
        return new GuiUnionPanel(0, 0, width, height);
    }

    private boolean isAncestorOrSelf(GuiComponent candidate) {
        GuiComponent cur = this;
        while (cur != null) {
            if (cur == candidate) return true;
            cur = cur.getParent();
        }
        return false;
    }

    public GuiUnionPanel attachWing(DockSide side, GuiPanel wing) {
        return attachWing(side, wing, 0);
    }

    public GuiUnionPanel attachWing(DockSide side, GuiPanel wing, int offsetAlongEdge) {
        if (side == null || wing == null || isAncestorOrSelf(wing)) return this;
        GuiComponent prevParent = wing.getParent();
        if (prevParent != null && prevParent != this) {
            if (prevParent instanceof GuiUnionPanel) {
                ((GuiUnionPanel) prevParent).detachWing(wing);
            } else {
                prevParent.removeChild(wing);
            }
        } else if (prevParent == this) {
            if (children.contains(wing)) removeChild(wing);
            wings.removeIf(e -> e.wing == wing);
        }
        wing.setSuppressChrome(true);
        wing.setParent(this);
        wing.onAttached(this);
        wings.add(new WingEntry(side, wing, offsetAlongEdge));
        positionWings();
        return this;
    }

    public void detachWing(GuiPanel wing) {
        if (wing == null) return;
        if (wings.removeIf(e -> e.wing == wing)) {
            getFocusManager().clearDangling(wing);
            wing.setSuppressChrome(false);
            wing.onDetached();
            wing.setParent(null);
        }
    }

    public List<WingEntry> getWings() { return Collections.unmodifiableList(wings); }

    public void positionWings() {
        for (int i = 0; i < wings.size(); i++) {
            WingEntry entry = wings.get(i);
            GuiPanel w = entry.wing;
            if (!w.isVisible()) continue;
            switch (entry.side) {
                case LEFT:   w.setX(-w.getWidth()); w.setY(entry.offset); break;
                case RIGHT:  w.setX(this.width); w.setY(entry.offset); break;
                case TOP:    w.setX(entry.offset); w.setY(-w.getHeight()); break;
                case BOTTOM: w.setX(entry.offset); w.setY(this.height); break;
            }
        }
    }

    @Override
    protected void invalidateAbs() {
        super.invalidateAbs();
        for (int i = 0; i < wings.size(); i++) wings.get(i).wing.invalidateAbs();
    }

    @Override
    protected void onEffectiveVisibilityChanged(boolean effectivelyVisible) {
        super.onEffectiveVisibilityChanged(effectivelyVisible);
        if (wings.isEmpty()) return;
        List<WingEntry> snap = new ArrayList<>(wings);
        for (int i = 0; i < snap.size(); i++) {
            GuiPanel w = snap.get(i).wing;
            w.onEffectiveVisibilityChanged(effectivelyVisible && w.isVisible());
        }
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        positionWings();
        if (!wings.isEmpty()) {
            List<WingEntry> snap = new ArrayList<>(wings);
            for (int i = 0; i < snap.size(); i++) snap.get(i).wing.update(deltaTime);
            positionWings();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!wings.isEmpty()) {
            List<WingEntry> snap = new ArrayList<>(wings);
            for (int i = 0; i < snap.size(); i++) snap.get(i).wing.destroy();
        }
    }

    private void accumulateUnionBounds(int[] bounds) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        if (absX < bounds[0]) bounds[0] = absX;
        if (absY < bounds[1]) bounds[1] = absY;
        if (absX + width > bounds[2]) bounds[2] = absX + width;
        if (absY + height > bounds[3]) bounds[3] = absY + height;
        for (int i = 0; i < wings.size(); i++) {
            WingEntry entry = wings.get(i);
            if (!UnionGeometry.isActiveWing(entry.wing)) continue;
            if (entry.wing instanceof GuiUnionPanel) {
                ((GuiUnionPanel) entry.wing).accumulateUnionBounds(bounds);
            } else {
                int wx = entry.wing.getAbsoluteX();
                int wy = entry.wing.getAbsoluteY();
                if (wx < bounds[0]) bounds[0] = wx;
                if (wy < bounds[1]) bounds[1] = wy;
                if (wx + entry.wing.getWidth() > bounds[2]) bounds[2] = wx + entry.wing.getWidth();
                if (wy + entry.wing.getHeight() > bounds[3]) bounds[3] = wy + entry.wing.getHeight();
            }
        }
    }

    public Rectangle getUnionBounds() {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        scratchBounds[0] = absX;
        scratchBounds[1] = absY;
        scratchBounds[2] = absX + width;
        scratchBounds[3] = absY + height;
        accumulateUnionBounds(scratchBounds);
        return new Rectangle(scratchBounds[0], scratchBounds[1], scratchBounds[2] - scratchBounds[0], scratchBounds[3] - scratchBounds[1]);
    }

    @Override
    protected boolean isClippedBy(IGraphics gfx) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        scratchBounds[0] = absX;
        scratchBounds[1] = absY;
        scratchBounds[2] = absX + width;
        scratchBounds[3] = absY + height;
        accumulateUnionBounds(scratchBounds);
        return gfx.isClipped(scratchBounds[0], scratchBounds[1], scratchBounds[2] - scratchBounds[0], scratchBounds[3] - scratchBounds[1]);
    }

    @Override
    protected boolean isMouseOver(int mouseX, int mouseY) {
        if (super.isMouseOver(mouseX, mouseY)) return true;
        for (int i = 0; i < wings.size(); i++) {
            GuiPanel w = wings.get(i).wing;
            if (UnionGeometry.isActiveWing(w) && w.isMouseOver(mouseX, mouseY)) return true;
        }
        return false;
    }

    @Override
    public GuiComponent getHoveredComponent(int mouseX, int mouseY) {
        if (!visible || !isMouseOver(mouseX, mouseY)) return null;
        for (int i = wings.size() - 1; i >= 0; i--) {
            GuiPanel w = wings.get(i).wing;
            if (UnionGeometry.isActiveWing(w)) {
                GuiComponent hovered = w.getHoveredComponent(mouseX, mouseY);
                if (hovered != null) return hovered;
            }
        }
        return super.getHoveredComponent(mouseX, mouseY);
    }

    @Override
    public GuiComponent getTooltipSource(int mouseX, int mouseY) {
        if (!visible || !isMouseOver(mouseX, mouseY)) return null;
        for (int i = wings.size() - 1; i >= 0; i--) {
            GuiPanel w = wings.get(i).wing;
            if (UnionGeometry.isActiveWing(w)) {
                GuiComponent source = w.getTooltipSource(mouseX, mouseY);
                if (source != null) return source;
            }
        }
        return super.getTooltipSource(mouseX, mouseY);
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (suppressChrome) return;
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        CornerRadii effMain = UnionGeometry.computeEffectiveMainRadii(this.cornerRadii, width, height, wings);
        if ((backgroundColor & 0xFF000000) != 0) gfx.drawRoundedRect(absX, absY, width, height, effMain, backgroundColor);
        for (int i = 0; i < wings.size(); i++) {
            WingEntry entry = wings.get(i);
            GuiPanel w = entry.wing;
            if (!UnionGeometry.isActiveWing(w)) continue;
            int wBg = (w.getBackgroundColor() & 0xFF000000) != 0 ? w.getBackgroundColor() : this.backgroundColor;
            if ((wBg & 0xFF000000) != 0) {
                gfx.drawRoundedRect(w.getAbsoluteX(), w.getAbsoluteY(), w.getWidth(), w.getHeight(),
                        UnionGeometry.computeEffectiveWingRadii(this.cornerRadii, entry), wBg);
            }
        }
        if (borderWidth <= 0 || (borderColor & 0xFF000000) == 0) return;

        int mainSides = BorderSides.ALL;
        for (int i = 0; i < wings.size(); i++) {
            if (UnionGeometry.isActiveWing(wings.get(i).wing)) {
                mainSides = BorderSides.without(mainSides, wings.get(i).side.toBorderSide());
            }
        }
        gfx.drawRoundedBorder(absX, absY, width, height, effMain, borderWidth, mainSides, borderColor);
        for (DockSide side : ALL_SIDES) {
            if (BorderSides.has(mainSides, side.toBorderSide())) continue;
            UnionGeometry.drawUncoveredEdgeSegments(gfx, absX, absY, width, height, side, effMain, borderWidth, borderColor, wings, scratchIntervals);
        }
        for (int i = 0; i < wings.size(); i++) {
            WingEntry entry = wings.get(i);
            GuiPanel w = entry.wing;
            if (!UnionGeometry.isActiveWing(w)) continue;
            int wBorderColor = (w.getBorderColor() & 0xFF000000) != 0 ? w.getBorderColor() : this.borderColor;
            int wBorderW = w.getBorderWidth() > 0 ? w.getBorderWidth() : this.borderWidth;
            int wingSides = BorderSides.without(BorderSides.ALL, entry.side.opposite().toBorderSide());
            gfx.drawRoundedBorder(w.getAbsoluteX(), w.getAbsoluteY(), w.getWidth(), w.getHeight(),
                    UnionGeometry.computeEffectiveWingRadii(this.cornerRadii, entry), wBorderW, wingSides, wBorderColor);
        }
    }

    @Override
    protected void renderChildren(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        super.renderChildren(gfx, mouseX, mouseY, partialTicks);
        for (int i = 0; i < wings.size(); i++) wings.get(i).wing.render(gfx, mouseX, mouseY, partialTicks);
    }

    @Override
    protected boolean dispatchChildrenMouseClick(int mouseX, int mouseY, int mouseButton) {
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = snap.size() - 1; i >= 0; i--) {
            if (snap.get(i).wing.onMouseClick(mouseX, mouseY, mouseButton)) return true;
        }
        return super.dispatchChildrenMouseClick(mouseX, mouseY, mouseButton);
    }

    @Override
    protected boolean dispatchChildrenMouseRelease(int mouseX, int mouseY, int state, GuiComponent skip) {
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = snap.size() - 1; i >= 0; i--) {
            GuiPanel w = snap.get(i).wing;
            if (w != skip && w.onMouseRelease(mouseX, mouseY, state)) return true;
        }
        return super.dispatchChildrenMouseRelease(mouseX, mouseY, state, skip);
    }

    @Override
    protected boolean dispatchChildrenMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = snap.size() - 1; i >= 0; i--) {
            if (snap.get(i).wing.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick)) return true;
        }
        return super.dispatchChildrenMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected boolean dispatchChildrenKeyPress(char typedChar, int keyCode) {
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = snap.size() - 1; i >= 0; i--) {
            if (snap.get(i).wing.onKeyPress(typedChar, keyCode)) return true;
        }
        return super.dispatchChildrenKeyPress(typedChar, keyCode);
    }

    @Override
    protected boolean dispatchChildrenMouseScroll(int mouseX, int mouseY, int wheel, GuiComponent skip) {
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = snap.size() - 1; i >= 0; i--) {
            GuiPanel w = snap.get(i).wing;
            if (w != skip && w.onMouseScroll(mouseX, mouseY, wheel)) return true;
        }
        return super.dispatchChildrenMouseScroll(mouseX, mouseY, wheel, skip);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        List<WingEntry> snap = wings.isEmpty() ? Collections.emptyList() : new ArrayList<>(wings);
        for (int i = 0; i < snap.size(); i++) snap.get(i).wing.handleMouseInput();
    }
}
