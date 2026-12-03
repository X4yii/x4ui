package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.client.gui.utils.Insets;

final class LayoutProps {
    int baseWidth;
    int baseHeight;
    int minWidth = 0;
    int maxWidth = Integer.MAX_VALUE;
    int minHeight = 0;
    int maxHeight = Integer.MAX_VALUE;
    float flexGrow = 0.0f;
    float flexShrink = 0.0f;
    float percentX = -1.0f;
    float percentY = -1.0f;
    float percentWidth = -1.0f;
    float percentHeight = -1.0f;
    Insets padding = Insets.ZERO;
    Insets margin = Insets.ZERO;

    LayoutProps(int baseWidth, int baseHeight) {
        this.baseWidth = baseWidth;
        this.baseHeight = baseHeight;
    }

    int clampWidth(int w) {
        return Math.max(minWidth, Math.min(maxWidth, Math.max(0, w)));
    }

    int clampHeight(int h) {
        return Math.max(minHeight, Math.min(maxHeight, Math.max(0, h)));
    }
}
