package com.x4yi.x4ui.client.gui.base;

import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiPanel;
import com.x4yi.x4ui.client.gui.component.GuiSlot;
import com.x4yi.x4ui.client.gui.component.layout.DockSide;
import com.x4yi.x4ui.client.gui.component.layout.FlexDirection;
import com.x4yi.x4ui.client.gui.utils.BorderSides;
import com.x4yi.x4ui.client.gui.utils.CornerRadii;
import com.x4yi.x4ui.client.gui.utils.UIConstants;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

final class ContainerSidePanelLayout {
    static final class SidePanelEntry {
        final DockSide side;
        final GuiComponent panel;
        final int offset;
        final int gap;
        final CornerRadii originalRadii;
        final int originalBorderSides;
        boolean lastVisible = true;
        int lastBaseW = -1;
        int lastBaseH = -1;

        SidePanelEntry(DockSide side, GuiComponent panel, int offset, int gap) {
            this.side = side;
            this.panel = panel;
            this.offset = offset;
            this.gap = gap;
            if (panel instanceof GuiPanel) {
                GuiPanel gp = (GuiPanel) panel;
                this.originalRadii = gp.getCornerRadii();
                this.originalBorderSides = gp.getBorderSides();
            } else {
                this.originalRadii = CornerRadii.ZERO;
                this.originalBorderSides = BorderSides.ALL;
            }
        }
    }

    private final List<SidePanelEntry> sidePanels = new ArrayList<>();
    private final List<Rectangle> sidePanelJeiAreas = new ArrayList<>();
    private boolean dirty = true;
    private int lastLayoutW = -1;
    private int lastLayoutH = -1;
    private int lastMainW = -1;
    private int lastMainH = -1;
    private int managedOriginalBorderSides = BorderSides.ALL;
    private GuiPanel trackedManagedWindow = null;

    boolean isEmpty() { return sidePanels.isEmpty(); }
    void markDirty() { this.dirty = true; }
    List<Rectangle> getJeiAreas() { return sidePanelJeiAreas; }

    void clear() {
        sidePanels.clear();
        sidePanelJeiAreas.clear();
        dirty = true;
        trackedManagedWindow = null;
    }

    void attach(DockSide side, GuiComponent panel, int offset, int gap, GuiPanel rootPanel) {
        if (side == null || panel == null) return;
        sidePanels.removeIf(e -> e.panel == panel);
        sidePanels.add(new SidePanelEntry(side, panel, offset, Math.max(0, gap)));
        dirty = true;
        if (rootPanel != null) {
            rootPanel.setFlexDirection(FlexDirection.ABSOLUTE);
            if (!rootPanel.getChildren().contains(panel)) {
                rootPanel.addChild(panel);
            }
        }
    }

    void attachAllToRoot(GuiPanel rootPanel) {
        if (rootPanel == null) return;
        for (int i = 0; i < sidePanels.size(); i++) {
            GuiComponent p = sidePanels.get(i).panel;
            if (!rootPanel.getChildren().contains(p)) {
                rootPanel.addChild(p);
            }
        }
    }

    boolean containsPoint(int mouseX, int mouseY) {
        for (int i = 0; i < sidePanels.size(); i++) {
            GuiComponent p = sidePanels.get(i).panel;
            if (p.isVisible() && p.contains(mouseX, mouseY)) return true;
        }
        return false;
    }

    boolean hasChanged(int screenW, int screenH, GuiPanel managedWindow, int xSize, int ySize) {
        if (dirty || screenW != lastLayoutW || screenH != lastLayoutH) return true;
        int curMainW = managedWindow != null ? managedWindow.getWidth() : xSize;
        int curMainH = managedWindow != null ? managedWindow.getHeight() : ySize;
        if (curMainW != lastMainW || curMainH != lastMainH) return true;
        for (int i = 0; i < sidePanels.size(); i++) {
            SidePanelEntry e = sidePanels.get(i);
            boolean vis = e.panel.isVisible();
            if (vis != e.lastVisible || (vis && (e.panel.getBaseWidth() != e.lastBaseW || e.panel.getBaseHeight() != e.lastBaseH))) {
                return true;
            }
        }
        return false;
    }

    int[] layoutAndSync(GuiPanel rootPanel, GuiPanel managedWindow, int screenW, int screenH, int xSize, int ySize) {
        if (rootPanel == null) return new int[] { 0, 0, xSize, ySize };
        int margin = UIConstants.SIDE_PANEL_GAP;
        int mainW = managedWindow != null ? managedWindow.getWidth() : xSize;
        int mainH = managedWindow != null ? managedWindow.getHeight() : ySize;
        if (managedWindow != null && managedWindow != trackedManagedWindow) {
            trackedManagedWindow = managedWindow;
            managedOriginalBorderSides = managedWindow.getBorderSides();
        }
        if (!sidePanels.isEmpty()) {
            rootPanel.setFlexDirection(FlexDirection.ABSOLUTE);
        }
        for (int i = 0; i < sidePanels.size(); i++) {
            GuiComponent p = sidePanels.get(i).panel;
            p.applyLayoutWidth(p.getBaseWidth());
            p.applyLayoutHeight(p.getBaseHeight());
        }

        int leftExtra = 0, rightExtra = 0, topExtra = 0, bottomExtra = 0;
        for (int i = 0; i < sidePanels.size(); i++) {
            SidePanelEntry e = sidePanels.get(i);
            if (!e.panel.isVisible()) continue;
            switch (e.side) {
                case LEFT:   leftExtra = Math.max(leftExtra, e.panel.getWidth() + e.gap); break;
                case RIGHT:  rightExtra = Math.max(rightExtra, e.panel.getWidth() + e.gap); break;
                case TOP:    topExtra = Math.max(topExtra, e.panel.getHeight() + e.gap); break;
                case BOTTOM: bottomExtra = Math.max(bottomExtra, e.panel.getHeight() + e.gap); break;
            }
        }
        int overflowW = (leftExtra + mainW + rightExtra) - Math.max(0, screenW - margin * 2);
        if (overflowW > 0) {
            shrinkSidePanels(true, overflowW);
            leftExtra = 0; rightExtra = 0;
            for (SidePanelEntry e : sidePanels) {
                if (!e.panel.isVisible()) continue;
                if (e.side == DockSide.LEFT) leftExtra = Math.max(leftExtra, e.panel.getWidth() + e.gap);
                if (e.side == DockSide.RIGHT) rightExtra = Math.max(rightExtra, e.panel.getWidth() + e.gap);
            }
        }
        int overflowH = (topExtra + mainH + bottomExtra) - Math.max(0, screenH - margin * 2);
        if (overflowH > 0) {
            shrinkSidePanels(false, overflowH);
            topExtra = 0; bottomExtra = 0;
            for (SidePanelEntry e : sidePanels) {
                if (!e.panel.isVisible()) continue;
                if (e.side == DockSide.TOP) topExtra = Math.max(topExtra, e.panel.getHeight() + e.gap);
                if (e.side == DockSide.BOTTOM) bottomExtra = Math.max(bottomExtra, e.panel.getHeight() + e.gap);
            }
        }

        int mainX = (screenW - mainW) / 2;
        int mainY = (screenH - mainH) / 2;
        if (mainX - leftExtra < margin) mainX = margin + leftExtra;
        if (mainX + mainW + rightExtra > screenW - margin) mainX = Math.max(margin + leftExtra, screenW - margin - rightExtra - mainW);
        if (mainY - topExtra < margin) mainY = margin + topExtra;
        if (mainY + mainH + bottomExtra > screenH - margin) mainY = Math.max(margin + topExtra, screenH - margin - bottomExtra - mainH);

        if (managedWindow != null) {
            managedWindow.setX(mainX);
            managedWindow.setY(mainY);
        }

        int mainBorderSides = managedOriginalBorderSides;
        for (int i = 0; i < sidePanels.size(); i++) {
            SidePanelEntry e = sidePanels.get(i);
            GuiComponent p = e.panel;
            if (!p.isVisible()) continue;
            int px = mainX, py = mainY;
            switch (e.side) {
                case LEFT:   px = mainX - e.gap - p.getWidth(); py = mainY + e.offset; break;
                case RIGHT:  px = mainX + mainW + e.gap; py = mainY + e.offset; break;
                case TOP:    px = mainX + e.offset; py = mainY - e.gap - p.getHeight(); break;
                case BOTTOM: px = mainX + e.offset; py = mainY + mainH + e.gap; break;
            }
            p.setX(px);
            p.setY(py);
            if (p instanceof GuiPanel) {
                GuiPanel gp = (GuiPanel) p;
                if (e.gap == 0) {
                    gp.setBorderSides(BorderSides.without(e.originalBorderSides, e.side.opposite().toBorderSide()));
                    gp.setCornerRadii(flattenTouchingCorners(e.originalRadii, e.side.opposite()));
                    mainBorderSides = BorderSides.without(mainBorderSides, e.side.toBorderSide());
                } else {
                    gp.setBorderSides(e.originalBorderSides);
                    gp.setCornerRadii(e.originalRadii);
                }
            }
        }
        if (managedWindow != null && !sidePanels.isEmpty()) {
            managedWindow.setBorderSides(mainBorderSides);
        }

        sidePanelJeiAreas.clear();
        if (managedWindow != null || !sidePanels.isEmpty()) {
            sidePanelJeiAreas.add(new Rectangle(mainX, mainY, mainW, mainH));
            for (SidePanelEntry e : sidePanels) {
                if (e.panel.isVisible()) {
                    sidePanelJeiAreas.add(new Rectangle(e.panel.getAbsoluteX(), e.panel.getAbsoluteY(), e.panel.getWidth(), e.panel.getHeight()));
                }
            }
        }
        this.dirty = false;
        this.lastLayoutW = screenW;
        this.lastLayoutH = screenH;
        this.lastMainW = mainW;
        this.lastMainH = mainH;
        for (SidePanelEntry e : sidePanels) {
            e.lastVisible = e.panel.isVisible();
            e.lastBaseW = e.panel.getBaseWidth();
            e.lastBaseH = e.panel.getBaseHeight();
        }
        syncSlotsRecursive(rootPanel);
        return new int[] { mainX, mainY, mainW, mainH };
    }

    private void shrinkSidePanels(boolean horizontal, int overflow) {
        int remaining = overflow;
        for (SidePanelEntry e : sidePanels) {
            if (!e.panel.isVisible()) continue;
            if (horizontal ? !e.side.isHorizontal() : !e.side.isVertical()) continue;
            GuiComponent p = e.panel;
            if (p.getFlexShrink() <= 0.0f) continue;
            int current = horizontal ? p.getWidth() : p.getHeight();
            int min = horizontal ? p.getMinWidth() : p.getMinHeight();
            int sub = Math.min(remaining, Math.max(0, current - min));
            if (sub > 0) {
                if (horizontal) p.applyLayoutWidth(current - sub);
                else p.applyLayoutHeight(current - sub);
                remaining -= sub;
            }
            if (remaining <= 0) break;
        }
    }

    private static CornerRadii flattenTouchingCorners(CornerRadii radii, DockSide touchingEdge) {
        switch (touchingEdge) {
            case LEFT:   return radii.withTopLeft(0).withBottomLeft(0);
            case RIGHT:  return radii.withTopRight(0).withBottomRight(0);
            case TOP:    return radii.withTopLeft(0).withTopRight(0);
            case BOTTOM: return radii.withBottomLeft(0).withBottomRight(0);
            default:     return radii;
        }
    }

    private static void syncSlotsRecursive(GuiComponent comp) {
        if (comp == null) return;
        if (comp instanceof GuiSlot) {
            ((GuiSlot) comp).update(0.0f);
            return;
        }
        List<GuiComponent> kids = comp.getChildren();
        for (int i = 0; i < kids.size(); i++) {
            syncSlotsRecursive(kids.get(i));
        }
    }
}
