package com.x4yi.x4ui.impl.client.gui;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.impl.client.font.VanillaFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.util.Arrays;

final class GLStateStack {
    private static final int INITIAL_CAPACITY = 32;

    private int depth = 0;
    private float[] alphaStack = new float[INITIAL_CAPACITY];
    private int[] colorTintStack = new int[INITIAL_CAPACITY];
    private IFont[] fontStack = new IFont[INITIAL_CAPACITY];
    private float[] txStack = new float[INITIAL_CAPACITY];
    private float[] tyStack = new float[INITIAL_CAPACITY];
    private float[] sxStack = new float[INITIAL_CAPACITY];
    private float[] syStack = new float[INITIAL_CAPACITY];

    private int clipDepth = 0;
    private int[] clipStack = new int[INITIAL_CAPACITY * 4];

    float currentAlpha = 1.0f;
    int currentColorTint = 0xFFFFFFFF;
    IFont activeFont = VanillaFont.INSTANCE;
    float tx = 0.0f;
    float ty = 0.0f;
    float sx = 1.0f;
    float sy = 1.0f;

    GLStateStack() {
    }

    void reset() {
        while (depth > 0) {
            restore();
        }
        clipDepth = 0;
        currentAlpha = 1.0f;
        currentColorTint = 0xFFFFFFFF;
        activeFont = VanillaFont.INSTANCE;
        tx = 0.0f;
        ty = 0.0f;
        sx = 1.0f;
        sy = 1.0f;
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        resetColor();
    }

    void save() {
        if (depth >= alphaStack.length) {
            int newCap = alphaStack.length * 2;
            alphaStack = Arrays.copyOf(alphaStack, newCap);
            colorTintStack = Arrays.copyOf(colorTintStack, newCap);
            fontStack = Arrays.copyOf(fontStack, newCap);
            txStack = Arrays.copyOf(txStack, newCap);
            tyStack = Arrays.copyOf(tyStack, newCap);
            sxStack = Arrays.copyOf(sxStack, newCap);
            syStack = Arrays.copyOf(syStack, newCap);
        }
        GlStateManager.pushMatrix();
        alphaStack[depth] = currentAlpha;
        colorTintStack[depth] = currentColorTint;
        fontStack[depth] = activeFont;
        txStack[depth] = tx;
        tyStack[depth] = ty;
        sxStack[depth] = sx;
        syStack[depth] = sy;
        depth++;
    }

    void restore() {
        if (depth <= 0) return;
        depth--;
        currentAlpha = alphaStack[depth];
        currentColorTint = colorTintStack[depth];
        activeFont = fontStack[depth];
        fontStack[depth] = null;
        tx = txStack[depth];
        ty = tyStack[depth];
        sx = sxStack[depth];
        sy = syStack[depth];
        GlStateManager.popMatrix();
    }

    void translate(float x, float y) {
        tx += x * sx;
        ty += y * sy;
        GlStateManager.translate(x, y, 0.0f);
    }

    void scale(float scaleX, float scaleY) {
        sx *= scaleX;
        sy *= scaleY;
        GlStateManager.scale(scaleX, scaleY, 1.0f);
    }

    void scale(float scaleX, float scaleY, float originX, float originY) {
        translate(originX, originY);
        scale(scaleX, scaleY);
        translate(-originX, -originY);
    }

    void setColor(int argb) {
        argb = applyTintAndAlpha(argb);
        float a = ((argb >> 24) & 0xFF) / 255.0f;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        GlStateManager.color(r, g, b, a);
    }

    private static float sanitizeAlpha(float alpha) {
        if (!Float.isFinite(alpha)) return 0.0f;
        return Math.max(0.0f, Math.min(1.0f, alpha));
    }

    void setColor(float r, float g, float b, float a) {
        float ta = (((currentColorTint >> 24) & 0xFF) / 255.0f) * sanitizeAlpha(currentAlpha);
        float tr = ((currentColorTint >> 16) & 0xFF) / 255.0f;
        float tg = ((currentColorTint >> 8) & 0xFF) / 255.0f;
        float tb = (currentColorTint & 0xFF) / 255.0f;
        GlStateManager.color(r * tr, g * tg, b * tb, sanitizeAlpha(a) * ta);
    }

    void resetColor() {
        float a = (((currentColorTint >> 24) & 0xFF) / 255.0f) * sanitizeAlpha(currentAlpha);
        float r = ((currentColorTint >> 16) & 0xFF) / 255.0f;
        float g = ((currentColorTint >> 8) & 0xFF) / 255.0f;
        float b = (currentColorTint & 0xFF) / 255.0f;
        GlStateManager.color(r, g, b, a);
    }

    int applyTintAndAlpha(int color) {
        if (currentAlpha != 1.0f) {
            float clampedAlpha = sanitizeAlpha(currentAlpha);
            int a = Math.max(0, Math.min(255, (int) (((color >>> 24) & 0xFF) * clampedAlpha)));
            color = (a << 24) | (color & 0x00FFFFFF);
        }
        if (currentColorTint != 0xFFFFFFFF) {
            color = multiplyColors(color, currentColorTint);
        }
        return color;
    }

    static int multiplyColors(int c1, int c2) {
        int a = (((c1 >> 24) & 0xFF) * ((c2 >> 24) & 0xFF)) / 255;
        int r = (((c1 >> 16) & 0xFF) * ((c2 >> 16) & 0xFF)) / 255;
        int g = (((c1 >> 8) & 0xFF) * ((c2 >> 8) & 0xFF)) / 255;
        int b = ((c1 & 0xFF) * (c2 & 0xFF)) / 255;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    void pushClip(Minecraft mc, int x, int y, int width, int height) {
        if ((clipDepth + 1) * 4 > clipStack.length) {
            clipStack = Arrays.copyOf(clipStack, clipStack.length * 2);
        }
        double ax1 = (double) x * sx + tx;
        double ax2 = ((double) x + width) * sx + tx;
        double ay1 = (double) y * sy + ty;
        double ay2 = ((double) y + height) * sy + ty;
        int finalX = (int) Math.floor(Math.min(ax1, ax2));
        int finalY = (int) Math.floor(Math.min(ay1, ay2));
        int finalX2 = (int) Math.ceil(Math.max(ax1, ax2));
        int finalY2 = (int) Math.ceil(Math.max(ay1, ay2));
        int finalW = Math.max(0, finalX2 - finalX);
        int finalH = Math.max(0, finalY2 - finalY);
        if (clipDepth > 0) {
            int parentIdx = (clipDepth - 1) * 4;
            int px = clipStack[parentIdx];
            int py = clipStack[parentIdx + 1];
            int pw = clipStack[parentIdx + 2];
            int ph = clipStack[parentIdx + 3];
            int nx = Math.max(finalX, px);
            int ny = Math.max(finalY, py);
            int nx2 = Math.min(finalX + finalW, px + pw);
            int ny2 = Math.min(finalY + finalH, py + ph);
            finalX = nx;
            finalY = ny;
            finalW = Math.max(0, nx2 - nx);
            finalH = Math.max(0, ny2 - ny);
        }
        int idx = clipDepth * 4;
        clipStack[idx] = finalX;
        clipStack[idx + 1] = finalY;
        clipStack[idx + 2] = finalW;
        clipStack[idx + 3] = finalH;
        clipDepth++;
        applyScissor(mc, finalX, finalY, finalW, finalH);
    }

    void popClip(Minecraft mc) {
        if (clipDepth <= 0) return;
        clipDepth--;
        if (clipDepth == 0) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            int idx = (clipDepth - 1) * 4;
            applyScissor(mc, clipStack[idx], clipStack[idx + 1], clipStack[idx + 2], clipStack[idx + 3]);
        }
    }

    void clearClip() {
        if (clipDepth > 0) {
            clipDepth = 0;
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    boolean isClipped(int x, int y, int width, int height) {
        if (clipDepth == 0) return false;
        double ax1 = (double) x * sx + tx;
        double ax2 = ((double) x + width) * sx + tx;
        double ay1 = (double) y * sy + ty;
        double ay2 = ((double) y + height) * sy + ty;
        int rx = (int) Math.floor(Math.min(ax1, ax2));
        int ry = (int) Math.floor(Math.min(ay1, ay2));
        int rx2 = (int) Math.ceil(Math.max(ax1, ax2));
        int ry2 = (int) Math.ceil(Math.max(ay1, ay2));
        int idx = (clipDepth - 1) * 4;
        int cx = clipStack[idx];
        int cy = clipStack[idx + 1];
        int cw = clipStack[idx + 2];
        int ch = clipStack[idx + 3];
        return rx2 <= cx || rx >= cx + cw || ry2 <= cy || ry >= cy + ch;
    }

    private void applyScissor(Minecraft mc, int x, int y, int w, int h) {
        int scale = GLGraphics.getScaleFactor(mc);
        int displayH = mc != null ? mc.displayHeight : 0;
        int scissorX = x * scale;
        int scissorY = displayH - (y + h) * scale;
        int scissorW = Math.max(0, w * scale);
        int scissorH = Math.max(0, h * scale);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(scissorX, scissorY, scissorW, scissorH);
    }
}
