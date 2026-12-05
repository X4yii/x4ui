package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.layout.DockSide;
import com.x4yi.x4ui.client.gui.utils.CornerRadii;

import java.util.Comparator;
import java.util.List;

final class UnionGeometry {
    static final Comparator<int[]> INTERVAL_COMPARATOR = Comparator.comparingInt(a -> a[0]);

    private UnionGeometry() {}

    static boolean isActiveWing(GuiPanel w) {
        return w != null && w.isVisible() && w.getWidth() > 0 && w.getHeight() > 0;
    }

    static CornerRadii computeEffectiveMainRadii(CornerRadii base, int width, int height, List<GuiUnionPanel.WingEntry> wings) {
        CornerRadii r = base;
        for (int i = 0; i < wings.size(); i++) {
            GuiUnionPanel.WingEntry entry = wings.get(i);
            if (!isActiveWing(entry.wing)) continue;
            int wx = entry.wing.getX();
            int wy = entry.wing.getY();
            int ww = entry.wing.getWidth();
            int wh = entry.wing.getHeight();
            switch (entry.side) {
                case LEFT:
                    if (wy <= 0 && wy + wh > 0) r = r.withTopLeft(0);
                    if (wy < height && wy + wh >= height) r = r.withBottomLeft(0);
                    break;
                case RIGHT:
                    if (wy <= 0 && wy + wh > 0) r = r.withTopRight(0);
                    if (wy < height && wy + wh >= height) r = r.withBottomRight(0);
                    break;
                case TOP:
                    if (wx <= 0 && wx + ww > 0) r = r.withTopLeft(0);
                    if (wx < width && wx + ww >= width) r = r.withTopRight(0);
                    break;
                case BOTTOM:
                    if (wx <= 0 && wx + ww > 0) r = r.withBottomLeft(0);
                    if (wx < width && wx + ww >= width) r = r.withBottomRight(0);
                    break;
            }
        }
        return r.clamp(width, height);
    }

    static CornerRadii computeEffectiveWingRadii(CornerRadii mainRadii, GuiUnionPanel.WingEntry entry) {
        CornerRadii wr = entry.wing.getCornerRadii();
        if (wr.isZero()) wr = mainRadii;
        switch (entry.side) {
            case LEFT:   return wr.withTopRight(0).withBottomRight(0);
            case RIGHT:  return wr.withTopLeft(0).withBottomLeft(0);
            case TOP:    return wr.withBottomLeft(0).withBottomRight(0);
            case BOTTOM: return wr.withTopLeft(0).withTopRight(0);
            default:     return wr;
        }
    }

    static void drawUncoveredEdgeSegments(IGraphics gfx, int absX, int absY, int width, int height,
                                          DockSide side, CornerRadii effMain, int bw, int color,
                                          List<GuiUnionPanel.WingEntry> wings, List<int[]> scratch) {
        scratch.clear();
        int edgeStart;
        int edgeEnd;
        if (side.isHorizontal()) {
            edgeStart = (side == DockSide.LEFT) ? effMain.topLeft : effMain.topRight;
            edgeEnd = height - ((side == DockSide.LEFT) ? effMain.bottomLeft : effMain.bottomRight);
            for (int i = 0; i < wings.size(); i++) {
                GuiUnionPanel.WingEntry entry = wings.get(i);
                if (entry.side == side && isActiveWing(entry.wing)) {
                    int s = Math.max(edgeStart, entry.wing.getY());
                    int e = Math.min(edgeEnd, entry.wing.getY() + entry.wing.getHeight());
                    if (e > s) scratch.add(new int[] { s, e });
                }
            }
        } else {
            edgeStart = (side == DockSide.TOP) ? effMain.topLeft : effMain.bottomLeft;
            edgeEnd = width - ((side == DockSide.TOP) ? effMain.topRight : effMain.bottomRight);
            for (int i = 0; i < wings.size(); i++) {
                GuiUnionPanel.WingEntry entry = wings.get(i);
                if (entry.side == side && isActiveWing(entry.wing)) {
                    int s = Math.max(edgeStart, entry.wing.getX());
                    int e = Math.min(edgeEnd, entry.wing.getX() + entry.wing.getWidth());
                    if (e > s) scratch.add(new int[] { s, e });
                }
            }
        }
        if (edgeEnd <= edgeStart) return;
        if (scratch.size() > 1) scratch.sort(INTERVAL_COMPARATOR);

        int cursor = edgeStart;
        for (int i = 0; i < scratch.size(); i++) {
            int[] seg = scratch.get(i);
            if (seg[0] > cursor) drawEdgeSpan(gfx, absX, absY, width, height, side, cursor, seg[0], bw, color);
            if (seg[1] > cursor) cursor = seg[1];
        }
        if (cursor < edgeEnd) {
            drawEdgeSpan(gfx, absX, absY, width, height, side, cursor, edgeEnd, bw, color);
        }
    }

    private static void drawEdgeSpan(IGraphics gfx, int absX, int absY, int width, int height, DockSide side, int start, int end, int bw, int color) {
        int len = end - start;
        if (len <= 0) return;
        switch (side) {
            case LEFT:   gfx.drawRect(absX, absY + start, bw, len, color); break;
            case RIGHT:  gfx.drawRect(absX + width - bw, absY + start, bw, len, color); break;
            case TOP:    gfx.drawRect(absX + start, absY, len, bw, color); break;
            case BOTTOM: gfx.drawRect(absX + start, absY + height - bw, len, bw, color); break;
        }
    }
}
