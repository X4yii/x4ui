package com.x4yi.x4ui.client.gui.component.image;

import com.x4yi.x4ui.client.gui.utils.Insets;
import com.x4yi.x4ui.client.gui.utils.UIConstants;

public final class NineSliceConfig {
    private final Insets textureInsets;
    private final Insets borderInsets;
    private final int textureWidth;
    private final int textureHeight;
    private final boolean fillCenter;

    public NineSliceConfig(int sliceSize, int textureWidth, int textureHeight) {
        this(new Insets(sliceSize), null, textureWidth, textureHeight, true);
    }

    public NineSliceConfig(Insets insets, int textureWidth, int textureHeight) {
        this(insets, null, textureWidth, textureHeight, true);
    }

    public NineSliceConfig(Insets textureInsets, int borderSize, int textureWidth, int textureHeight) {
        this(textureInsets, new Insets(borderSize), textureWidth, textureHeight, true);
    }

    public NineSliceConfig(int sliceSize, int borderSize, int textureWidth, int textureHeight) {
        this(new Insets(sliceSize), new Insets(borderSize), textureWidth, textureHeight, true);
    }

    public NineSliceConfig(Insets textureInsets, Insets borderInsets, int textureWidth, int textureHeight) {
        this(textureInsets, borderInsets, textureWidth, textureHeight, true);
    }

    public NineSliceConfig(Insets textureInsets, Insets borderInsets, int textureWidth, int textureHeight, boolean fillCenter) {
        this.textureWidth = Math.max(1, textureWidth);
        this.textureHeight = Math.max(1, textureHeight);
        this.textureInsets = clampInsets(textureInsets != null ? textureInsets : Insets.ZERO, this.textureWidth, this.textureHeight);
        this.borderInsets = borderInsets != null ? borderInsets : calculateDefaultBorder(this.textureInsets, this.textureWidth, this.textureHeight);
        this.fillCenter = fillCenter;
    }

    private static Insets clampInsets(Insets in, int texW, int texH) {
        int l = Math.max(0, in.left);
        int r = Math.max(0, in.right);
        int t = Math.max(0, in.top);
        int b = Math.max(0, in.bottom);
        if (l + r > texW) {
            float sx = (float) texW / (l + r);
            l = Math.round(l * sx);
            r = texW - l;
        }
        if (t + b > texH) {
            float sy = (float) texH / (t + b);
            t = Math.round(t * sy);
            b = texH - t;
        }
        return new Insets(t, r, b, l);
    }

    private static Insets calculateDefaultBorder(Insets insets, int texWidth, int texHeight) {
        if (insets == null) return Insets.ZERO;
        int threshold = UIConstants.NINESLICE_HIGHRES_THRESHOLD;
        if (texWidth > threshold || texHeight > threshold) {
            float scaleX = texWidth > threshold ? (float) threshold / texWidth : 1.0f;
            float scaleY = texHeight > threshold ? (float) threshold / texHeight : 1.0f;
            int left = Math.max(1, Math.round(insets.left * scaleX));
            int right = Math.max(1, Math.round(insets.right * scaleX));
            int top = Math.max(1, Math.round(insets.top * scaleY));
            int bottom = Math.max(1, Math.round(insets.bottom * scaleY));
            return new Insets(top, right, bottom, left);
        }
        return insets;
    }

    public NineSliceConfig withBorder(int borderSize) {
        return new NineSliceConfig(this.textureInsets, new Insets(borderSize), this.textureWidth, this.textureHeight, this.fillCenter);
    }

    public NineSliceConfig withBorder(Insets borderInsets) {
        return new NineSliceConfig(this.textureInsets, borderInsets, this.textureWidth, this.textureHeight, this.fillCenter);
    }

    public NineSliceConfig withFillCenter(boolean fillCenter) {
        return new NineSliceConfig(this.textureInsets, this.borderInsets, this.textureWidth, this.textureHeight, fillCenter);
    }

    public Insets getTextureInsets() { return textureInsets; }
    public Insets getBorderInsets() { return borderInsets; }
    public boolean isFillCenter() { return fillCenter; }
    public int getTextureWidth() { return textureWidth; }
    public int getTextureHeight() { return textureHeight; }
}
