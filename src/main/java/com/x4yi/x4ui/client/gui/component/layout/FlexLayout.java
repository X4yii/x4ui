package com.x4yi.x4ui.client.gui.component.layout;

import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiPanel;
import com.x4yi.x4ui.client.gui.utils.Insets;

import java.util.ArrayList;
import java.util.List;

public class FlexLayout implements ILayoutManager {
    public FlexDirection flexDirection = FlexDirection.ABSOLUTE;
    public int gap = 0;
    public int crossGap = -1;
    public boolean flexWrap = false;
    public boolean hugContent = false;
    public FlexAlign alignItems = FlexAlign.START;
    public FlexAlign justifyContent = FlexAlign.START;

    public FlexLayout() {}

    public FlexLayout(FlexDirection direction, int gap, boolean flexWrap) {
        this(direction, gap, flexWrap, false);
    }

    public FlexLayout(FlexDirection direction, int gap, boolean flexWrap, boolean hugContent) {
        this.flexDirection = direction;
        this.gap = gap;
        this.flexWrap = flexWrap;
        this.hugContent = hugContent;
    }

    public FlexLayout setFlexDirection(FlexDirection direction) { this.flexDirection = direction; return this; }
    public FlexLayout setGap(int gap) { this.gap = gap; return this; }
    public FlexLayout setCrossGap(int crossGap) { this.crossGap = crossGap; return this; }
    public FlexLayout withCrossGap(int crossGap) { return setCrossGap(crossGap); }
    public int getCrossGap() { return crossGap >= 0 ? crossGap : gap; }
    public FlexLayout setFlexWrap(boolean flexWrap) { this.flexWrap = flexWrap; return this; }
    public FlexLayout setHugContent(boolean hugContent) { this.hugContent = hugContent; return this; }
    public FlexLayout withHugContent(boolean hugContent) { return setHugContent(hugContent); }
    public boolean isHugContent() { return hugContent; }
    public FlexLayout setAlignItems(FlexAlign alignItems) { this.alignItems = alignItems != null ? alignItems : FlexAlign.START; return this; }
    public FlexLayout withAlignItems(FlexAlign alignItems) { return setAlignItems(alignItems); }
    public FlexLayout setJustifyContent(FlexAlign justifyContent) { this.justifyContent = justifyContent != null ? justifyContent : FlexAlign.START; return this; }
    public FlexLayout withJustifyContent(FlexAlign justifyContent) { return setJustifyContent(justifyContent); }

    private static boolean isSpacer(GuiComponent child) {
        return child instanceof GuiPanel && ((GuiPanel) child).isFlexSpacer();
    }

    @Override
    public void layout(GuiComponent parent, List<GuiComponent> children) {
        if (flexDirection == FlexDirection.ABSOLUTE) return;
        Insets padding = parent.getPadding();
        int innerW = Math.max(0, parent.getWidth() - padding.left - padding.right);
        int innerH = Math.max(0, parent.getHeight() - padding.top - padding.bottom);
        boolean adjustH = parent.getPercentHeight() < 0 && hugContent;
        boolean adjustW = parent.getPercentWidth() < 0 && hugContent;

        List<GuiComponent> visible = new ArrayList<>();
        for (int i = 0; i < children.size(); i++) {
            GuiComponent child = children.get(i);
            if (child.isVisible()) visible.add(child);
        }
        if (flexWrap) {
            layoutWrapped(parent, visible, padding, innerW, innerH, adjustW, adjustH);
        } else {
            layoutSingleLine(parent, visible, padding, innerW, innerH, adjustW, adjustH);
        }
    }

    private void layoutSingleLine(GuiComponent parent, List<GuiComponent> visible, Insets padding, int innerW, int innerH, boolean adjustW, boolean adjustH) {
        int n = visible.size();
        int[] resolvedMain = new int[n];
        int[] minMain = new int[n];
        int[] maxMain = new int[n];
        float[] growWeights = new float[n];
        float[] shrinkWeights = new float[n];
        boolean horizontal = flexDirection == FlexDirection.HORIZONTAL;

        int totalBaseMain = 0;
        int totalMarginsMain = 0;
        int maxCross = 0;
        for (int i = 0; i < n; i++) {
            GuiComponent child = visible.get(i);
            Insets margin = child.getMargin();
            if (isSpacer(child)) {
                resolvedMain[i] = 0;
                minMain[i] = 0;
                maxMain[i] = Integer.MAX_VALUE;
                growWeights[i] = child.getFlexGrow() > 0.0f ? child.getFlexGrow() : 1.0f;
                shrinkWeights[i] = 0.0f;
                continue;
            }
            if (horizontal) {
                if (alignItems == FlexAlign.STRETCH && !adjustH && child.getPercentHeight() < 0) {
                    child.applyLayoutHeight(Math.max(0, innerH - margin.top - margin.bottom));
                }
                int rawBase = (child.getFlexGrow() > 0.0f || child.getFlexShrink() > 0.0f) ? child.getBaseWidth() : child.getWidth();
                int base = child.clampWidth(rawBase);
                resolvedMain[i] = base;
                minMain[i] = child.getMinWidth();
                maxMain[i] = child.getMaxWidth();
                growWeights[i] = child.getFlexGrow();
                shrinkWeights[i] = child.getFlexShrink() * Math.max(1, base);
                totalBaseMain += base;
                totalMarginsMain += margin.left + margin.right;
                maxCross = Math.max(maxCross, child.getHeight() + margin.top + margin.bottom);
            } else {
                if (alignItems == FlexAlign.STRETCH && !adjustW && child.getPercentWidth() < 0) {
                    child.applyLayoutWidth(Math.max(0, innerW - margin.left - margin.right));
                }
                int rawBase = (child.getFlexGrow() > 0.0f || child.getFlexShrink() > 0.0f) ? child.getBaseHeight() : child.getHeight();
                int base = child.clampHeight(rawBase);
                resolvedMain[i] = base;
                minMain[i] = child.getMinHeight();
                maxMain[i] = child.getMaxHeight();
                growWeights[i] = child.getFlexGrow();
                shrinkWeights[i] = child.getFlexShrink() * Math.max(1, base);
                totalBaseMain += base;
                totalMarginsMain += margin.top + margin.bottom;
                maxCross = Math.max(maxCross, child.getWidth() + margin.left + margin.right);
            }
        }

        int totalGaps = n > 1 ? gap * (n - 1) : 0;
        int usedMain = totalBaseMain + totalMarginsMain + totalGaps;
        int availableMain = horizontal ? innerW : innerH;
        int deltaMain = availableMain - usedMain;
        boolean adjustMain = horizontal ? adjustW : adjustH;

        if (!adjustMain && deltaMain > 0) {
            distributeGrow(resolvedMain, maxMain, growWeights, deltaMain);
        } else if (!adjustMain && deltaMain < 0) {
            distributeShrink(resolvedMain, minMain, shrinkWeights, -deltaMain);
        }

        int finalUsedMain = totalMarginsMain + totalGaps;
        for (int i = 0; i < n; i++) finalUsedMain += resolvedMain[i];
        int freeMain = adjustMain ? 0 : Math.max(0, availableMain - finalUsedMain);
        int mainOffset = 0;
        int extraGapBase = 0;
        int extraGapRem = 0;
        if (freeMain > 0 && n > 0) {
            if (justifyContent == FlexAlign.SPACE_BETWEEN) {
                if (n > 1) {
                    extraGapBase = freeMain / (n - 1);
                    extraGapRem = freeMain % (n - 1);
                }
            } else if (justifyContent == FlexAlign.SPACE_AROUND) {
                int slot = freeMain / n;
                mainOffset = slot / 2;
                extraGapBase = slot;
                extraGapRem = freeMain % n;
            } else if (justifyContent == FlexAlign.SPACE_EVENLY) {
                int slot = freeMain / (n + 1);
                mainOffset = slot;
                extraGapBase = slot;
                extraGapRem = freeMain % (n + 1);
            } else {
                mainOffset = computeAlignOffset(justifyContent, freeMain);
            }
        }
        int currentMain = (horizontal ? padding.left : padding.top) + mainOffset;

        for (int i = 0; i < n; i++) {
            GuiComponent child = visible.get(i);
            Insets margin = child.getMargin();
            int stepGap = gap + extraGapBase + (i < extraGapRem ? 1 : 0);
            if (isSpacer(child)) {
                if (horizontal) {
                    child.setX(currentMain);
                    child.setY(padding.top);
                    child.applyLayoutWidth(resolvedMain[i]);
                    child.applyLayoutHeight(0);
                } else {
                    child.setX(padding.left);
                    child.setY(currentMain);
                    child.applyLayoutWidth(0);
                    child.applyLayoutHeight(resolvedMain[i]);
                }
                currentMain += resolvedMain[i] + stepGap;
                continue;
            }
            if (horizontal) {
                child.applyLayoutWidth(resolvedMain[i]);
                int childCross = child.getHeight() + margin.top + margin.bottom;
                int crossBase = adjustH ? maxCross : innerH;
                int crossOffset = computeAlignOffset(alignItems, Math.max(0, crossBase - childCross));
                child.setX(currentMain + margin.left);
                child.setY(padding.top + crossOffset + margin.top);
                currentMain += resolvedMain[i] + margin.left + margin.right + stepGap;
            } else {
                child.applyLayoutHeight(resolvedMain[i]);
                int childCross = child.getWidth() + margin.left + margin.right;
                int crossBase = adjustW ? maxCross : innerW;
                int crossOffset = computeAlignOffset(alignItems, Math.max(0, crossBase - childCross));
                child.setX(padding.left + crossOffset + margin.left);
                child.setY(currentMain + margin.top);
                currentMain += resolvedMain[i] + margin.top + margin.bottom + stepGap;
            }
        }

        if (horizontal) {
            if (adjustW) parent.applyLayoutWidth(padding.left + (visible.isEmpty() ? 0 : finalUsedMain) + padding.right);
            if (adjustH) parent.applyLayoutHeight(padding.top + maxCross + padding.bottom);
        } else {
            if (adjustH) parent.applyLayoutHeight(padding.top + (visible.isEmpty() ? 0 : finalUsedMain) + padding.bottom);
            if (adjustW) parent.applyLayoutWidth(padding.left + maxCross + padding.right);
        }
    }

    private static void distributeGrow(int[] resolved, int[] maxMain, float[] weights, int delta) {
        int n = resolved.length;
        boolean[] frozen = new boolean[n];
        int remaining = delta;
        while (remaining > 0) {
            double totalGrow = 0.0;
            for (int i = 0; i < n; i++) {
                if (!frozen[i] && weights[i] > 0.0f && resolved[i] < maxMain[i]) {
                    totalGrow += weights[i];
                } else if (!frozen[i]) {
                    frozen[i] = true;
                }
            }
            if (totalGrow <= 0.0) break;
            int distributed = 0;
            boolean hitBound = false;
            int active = remaining;
            for (int i = 0; i < n; i++) {
                if (frozen[i]) continue;
                int share = (int) Math.floor(active * (weights[i] / totalGrow));
                if (share == 0 && remaining - distributed > 0) share = 1;
                int add = Math.min(share, Math.min(maxMain[i] - resolved[i], remaining - distributed));
                if (add > 0) {
                    resolved[i] += add;
                    distributed += add;
                }
                if (resolved[i] >= maxMain[i]) {
                    frozen[i] = true;
                    hitBound = true;
                }
            }
            remaining -= distributed;
            if (distributed == 0 && !hitBound) break;
        }
    }

    private static void distributeShrink(int[] resolved, int[] minMain, float[] weights, int overflow) {
        int n = resolved.length;
        boolean[] frozen = new boolean[n];
        int remaining = overflow;
        while (remaining > 0) {
            double totalShrink = 0.0;
            for (int i = 0; i < n; i++) {
                if (!frozen[i] && weights[i] > 0.0f && resolved[i] > minMain[i]) {
                    totalShrink += weights[i];
                } else if (!frozen[i]) {
                    frozen[i] = true;
                }
            }
            if (totalShrink <= 0.0) break;
            int reduced = 0;
            boolean hitBound = false;
            int active = remaining;
            for (int i = 0; i < n; i++) {
                if (frozen[i]) continue;
                int share = (int) Math.floor(active * (weights[i] / totalShrink));
                if (share == 0 && remaining - reduced > 0) share = 1;
                int sub = Math.min(share, Math.min(resolved[i] - minMain[i], remaining - reduced));
                if (sub > 0) {
                    resolved[i] -= sub;
                    reduced += sub;
                }
                if (resolved[i] <= minMain[i]) {
                    frozen[i] = true;
                    hitBound = true;
                }
            }
            remaining -= reduced;
            if (reduced == 0 && !hitBound) break;
        }
    }

    private static int computeAlignOffset(FlexAlign align, int freeSpace) {
        if (freeSpace <= 0) return 0;
        if (align == FlexAlign.CENTER) return freeSpace / 2;
        if (align == FlexAlign.END) return freeSpace;
        return 0;
    }

    private void layoutWrapped(GuiComponent parent, List<GuiComponent> visible, Insets padding, int innerW, int innerH, boolean adjustW, boolean adjustH) {
        boolean horizontal = flexDirection == FlexDirection.HORIZONTAL;
        int limit = horizontal ? innerW : innerH;
        int lineGap = getCrossGap();
        int crossPos = horizontal ? padding.top : padding.left;
        List<GuiComponent> line = new ArrayList<>();
        int lineMain = 0;
        int lineCross = 0;

        for (int i = 0; i < visible.size(); i++) {
            GuiComponent child = visible.get(i);
            Insets m = child.getMargin();
            int cMain = horizontal ? (child.clampWidth(child.getWidth()) + m.left + m.right) : (child.clampHeight(child.getHeight()) + m.top + m.bottom);
            int cCross = horizontal ? (child.clampHeight(child.getHeight()) + m.top + m.bottom) : (child.clampWidth(child.getWidth()) + m.left + m.right);
            int added = line.isEmpty() ? cMain : (gap + cMain);
            if (!line.isEmpty() && limit > 0 && lineMain + added > limit) {
                placeWrappedLine(line, padding, crossPos, lineMain, lineCross, limit, horizontal);
                crossPos += lineCross + lineGap;
                line.clear();
                lineMain = 0;
                lineCross = 0;
            }
            line.add(child);
            lineMain += line.size() == 1 ? cMain : (gap + cMain);
            lineCross = Math.max(lineCross, cCross);
        }
        if (!line.isEmpty()) {
            placeWrappedLine(line, padding, crossPos, lineMain, lineCross, limit, horizontal);
            crossPos += lineCross;
        }
        if (horizontal && adjustH) {
            parent.applyLayoutHeight(crossPos + padding.bottom);
        } else if (!horizontal && adjustW) {
            parent.applyLayoutWidth(crossPos + padding.right);
        }
    }

    private void placeWrappedLine(List<GuiComponent> line, Insets padding, int crossPos, int lineMain, int lineCross, int limit, boolean horizontal) {
        int n = line.size();
        int freeMain = limit > 0 ? Math.max(0, limit - lineMain) : 0;
        int mainOffset = 0;
        int extraGapBase = 0;
        int extraGapRem = 0;
        if (freeMain > 0 && n > 0) {
            if (justifyContent == FlexAlign.SPACE_BETWEEN) {
                if (n > 1) {
                    extraGapBase = freeMain / (n - 1);
                    extraGapRem = freeMain % (n - 1);
                }
            } else if (justifyContent == FlexAlign.SPACE_AROUND) {
                int slot = freeMain / n;
                mainOffset = slot / 2;
                extraGapBase = slot;
                extraGapRem = freeMain % n;
            } else if (justifyContent == FlexAlign.SPACE_EVENLY) {
                int slot = freeMain / (n + 1);
                mainOffset = slot;
                extraGapBase = slot;
                extraGapRem = freeMain % (n + 1);
            } else {
                mainOffset = computeAlignOffset(justifyContent, freeMain);
            }
        }
        int mainPos = (horizontal ? padding.left : padding.top) + mainOffset;
        for (int i = 0; i < n; i++) {
            GuiComponent c = line.get(i);
            Insets m = c.getMargin();
            int stepGap = gap + extraGapBase + (i < extraGapRem ? 1 : 0);
            if (horizontal) {
                int crossOff = computeAlignOffset(alignItems, Math.max(0, lineCross - (c.getHeight() + m.top + m.bottom)));
                c.setX(mainPos + m.left);
                c.setY(crossPos + crossOff + m.top);
                mainPos += c.getWidth() + m.left + m.right + stepGap;
            } else {
                int crossOff = computeAlignOffset(alignItems, Math.max(0, lineCross - (c.getWidth() + m.left + m.right)));
                c.setX(crossPos + crossOff + m.left);
                c.setY(mainPos + m.top);
                mainPos += c.getHeight() + m.top + m.bottom + stepGap;
            }
        }
    }
}
