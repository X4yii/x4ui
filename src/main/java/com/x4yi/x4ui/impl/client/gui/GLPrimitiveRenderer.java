package com.x4yi.x4ui.impl.client.gui;

import com.x4yi.x4ui.client.gui.utils.BorderSides;
import com.x4yi.x4ui.client.gui.utils.CornerRadii;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

final class GLPrimitiveRenderer {
    private static final int CIRCLE_SEGMENTS = 32;
    private static final double[] COS_TABLE = new double[CIRCLE_SEGMENTS + 1];
    private static final double[] SIN_TABLE = new double[CIRCLE_SEGMENTS + 1];

    static {
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            double angle = (Math.PI * 2.0 * i) / CIRCLE_SEGMENTS;
            COS_TABLE[i] = Math.cos(angle);
            SIN_TABLE[i] = Math.sin(angle);
        }
    }

    private GLPrimitiveRenderer() {}

    private static void setupSolidColor(int argb) {
        float a = ((argb >> 24) & 0xFF) / 255.0f;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(r, g, b, a);
    }

    private static void restoreSolidState() {
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    static void drawRect(int x, int y, int width, int height, int argb) {
        if (width <= 0 || height <= 0) return;
        setupSolidColor(argb);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
            addPosQuad(buf, x, y, width, height);
            tess.draw();
        } finally {
            restoreSolidState();
        }
    }

    static void drawRoundedRect(int x, int y, int width, int height, CornerRadii radii, int argb) {
        if (width <= 0 || height <= 0) return;
        if (radii == null || radii.isZero()) {
            drawRect(x, y, width, height, argb);
            return;
        }
        CornerRadii r = radii.clamp(width, height);
        setupSolidColor(argb);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
            buf.pos(x + width / 2.0, y + height / 2.0, 0.0D).endVertex();
            emitCorner(buf, x + r.topLeft, y + r.topLeft, r.topLeft, 24, 16, x, y);
            emitCorner(buf, x + r.bottomLeft, y + height - r.bottomLeft, r.bottomLeft, 16, 8, x, y + height);
            emitCorner(buf, x + width - r.bottomRight, y + height - r.bottomRight, r.bottomRight, 8, 0, x + width, y + height);
            emitCorner(buf, x + width - r.topRight, y + r.topRight, r.topRight, 32, 24, x + width, y);
            if (r.topLeft > 0) {
                buf.pos(x + r.topLeft + COS_TABLE[24] * r.topLeft, y + r.topLeft + SIN_TABLE[24] * r.topLeft, 0.0D).endVertex();
            } else {
                buf.pos(x, y, 0.0D).endVertex();
            }
            tess.draw();
        } finally {
            restoreSolidState();
        }
    }

    private static void emitCorner(BufferBuilder buf, int cx, int cy, int r, int startIdx, int endIdx, int fallbackX, int fallbackY) {
        if (r > 0) {
            for (int i = startIdx; i >= endIdx; i--) {
                buf.pos(cx + COS_TABLE[i] * r, cy + SIN_TABLE[i] * r, 0.0D).endVertex();
            }
        } else {
            buf.pos(fallbackX, fallbackY, 0.0D).endVertex();
        }
    }

    static void drawBorder(int x, int y, int width, int height, int borderWidth, int borderSides, int argb) {
        if (borderWidth <= 0 || width <= 0 || height <= 0 || (borderSides & BorderSides.ALL) == 0) return;
        int bw = Math.min(borderWidth, Math.min(width, height));
        boolean hasTop = BorderSides.has(borderSides, BorderSides.TOP);
        boolean hasBottom = BorderSides.has(borderSides, BorderSides.BOTTOM);
        boolean hasLeft = BorderSides.has(borderSides, BorderSides.LEFT);
        boolean hasRight = BorderSides.has(borderSides, BorderSides.RIGHT);
        int vertY = y + (hasTop ? bw : 0);
        int vertH = height - (hasTop ? bw : 0) - (hasBottom ? bw : 0);
        setupSolidColor(argb);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
            if (hasTop) addPosQuad(buf, x, y, width, bw);
            if (hasBottom) addPosQuad(buf, x, y + height - bw, width, bw);
            if (vertH > 0) {
                if (hasLeft) addPosQuad(buf, x, vertY, bw, vertH);
                if (hasRight) addPosQuad(buf, x + width - bw, vertY, bw, vertH);
            }
            tess.draw();
        } finally {
            restoreSolidState();
        }
    }

    static void drawRoundedBorder(int x, int y, int width, int height, CornerRadii radii, int borderWidth, int borderSides, int argb) {
        if (width <= 0 || height <= 0 || borderWidth <= 0 || (borderSides & BorderSides.ALL) == 0) return;
        if (radii == null || radii.isZero()) {
            drawBorder(x, y, width, height, borderWidth, borderSides, argb);
            return;
        }
        CornerRadii r = radii.clamp(width, height);
        boolean hasTop = BorderSides.has(borderSides, BorderSides.TOP);
        boolean hasRight = BorderSides.has(borderSides, BorderSides.RIGHT);
        boolean hasBottom = BorderSides.has(borderSides, BorderSides.BOTTOM);
        boolean hasLeft = BorderSides.has(borderSides, BorderSides.LEFT);

        int effTL = (hasTop && hasLeft) ? r.topLeft : 0;
        int effTR = (hasTop && hasRight) ? r.topRight : 0;
        int effBR = (hasBottom && hasRight) ? r.bottomRight : 0;
        int effBL = (hasBottom && hasLeft) ? r.bottomLeft : 0;
        if (effTL == 0 && effTR == 0 && effBR == 0 && effBL == 0) {
            drawBorder(x, y, width, height, borderWidth, borderSides, argb);
            return;
        }
        int bw = Math.min(borderWidth, Math.min(width, height) / 2);
        if (bw <= 0) bw = 1;
        setupSolidColor(argb);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
            if (hasTop) {
                int xStart = x + effTL;
                int xEnd = x + width - effTR;
                if (xEnd > xStart) addPosQuad(buf, xStart, y, xEnd - xStart, bw);
            }
            if (hasBottom) {
                int xStart = x + effBL;
                int xEnd = x + width - effBR;
                if (xEnd > xStart) addPosQuad(buf, xStart, y + height - bw, xEnd - xStart, bw);
            }
            if (hasLeft) {
                int yStart = y + (effTL > 0 ? Math.max(effTL, bw) : (hasTop ? bw : 0));
                int yEnd = y + height - (effBL > 0 ? Math.max(effBL, bw) : (hasBottom ? bw : 0));
                if (yEnd > yStart) addPosQuad(buf, x, yStart, bw, yEnd - yStart);
            }
            if (hasRight) {
                int yStart = y + (effTR > 0 ? Math.max(effTR, bw) : (hasTop ? bw : 0));
                int yEnd = y + height - (effBR > 0 ? Math.max(effBR, bw) : (hasBottom ? bw : 0));
                if (yEnd > yStart) addPosQuad(buf, x + width - bw, yStart, bw, yEnd - yStart);
            }
            if (effTL > 0) emitArcQuads(buf, x + effTL, y + effTL, effTL, bw, 24, 16);
            if (effBL > 0) emitArcQuads(buf, x + effBL, y + height - effBL, effBL, bw, 16, 8);
            if (effBR > 0) emitArcQuads(buf, x + width - effBR, y + height - effBR, effBR, bw, 8, 0);
            if (effTR > 0) emitArcQuads(buf, x + width - effTR, y + effTR, effTR, bw, 32, 24);
            tess.draw();
        } finally {
            restoreSolidState();
        }
    }

    private static void emitArcQuads(BufferBuilder buf, int cx, int cy, int radius, int borderWidth, int startIdx, int endIdx) {
        int innerR = Math.max(0, radius - Math.min(borderWidth, radius));
        for (int i = startIdx; i > endIdx; i--) {
            int next = i - 1;
            buf.pos(cx + COS_TABLE[i] * innerR, cy + SIN_TABLE[i] * innerR, 0.0D).endVertex();
            buf.pos(cx + COS_TABLE[i] * radius, cy + SIN_TABLE[i] * radius, 0.0D).endVertex();
            buf.pos(cx + COS_TABLE[next] * radius, cy + SIN_TABLE[next] * radius, 0.0D).endVertex();
            buf.pos(cx + COS_TABLE[next] * innerR, cy + SIN_TABLE[next] * innerR, 0.0D).endVertex();
        }
    }

    static void drawLine(float x1, float y1, float x2, float y2, float thickness, int argb) {
        if (!Float.isFinite(thickness) || thickness <= 0.0f
                || !Float.isFinite(x1) || !Float.isFinite(y1) || !Float.isFinite(x2) || !Float.isFinite(y2)) return;
        setupSolidColor(argb);
        try {
            GL11.glLineWidth(thickness);
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
            buf.pos(x1, y1, 0.0D).endVertex();
            buf.pos(x2, y2, 0.0D).endVertex();
            tess.draw();
        } finally {
            GL11.glLineWidth(1.0f);
            restoreSolidState();
        }
    }

    static void drawCircle(float centerX, float centerY, float radius, int argb) {
        if (!Float.isFinite(radius) || radius <= 0.0f || !Float.isFinite(centerX) || !Float.isFinite(centerY)) return;
        setupSolidColor(argb);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
            buf.pos(centerX, centerY, 0.0D).endVertex();
            for (int i = CIRCLE_SEGMENTS; i >= 0; i--) {
                buf.pos(centerX + COS_TABLE[i] * radius, centerY + SIN_TABLE[i] * radius, 0.0D).endVertex();
            }
            tess.draw();
        } finally {
            restoreSolidState();
        }
    }

    static void drawGradient4Corners(int x, int y, int width, int height, int topLeft, int topRight, int bottomLeft, int bottomRight) {
        if (width <= 0 || height <= 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        try {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            buf.pos(x, y + height, 0.0D).color((bottomLeft >> 16) & 0xFF, (bottomLeft >> 8) & 0xFF, bottomLeft & 0xFF, (bottomLeft >> 24) & 0xFF).endVertex();
            buf.pos(x + width, y + height, 0.0D).color((bottomRight >> 16) & 0xFF, (bottomRight >> 8) & 0xFF, bottomRight & 0xFF, (bottomRight >> 24) & 0xFF).endVertex();
            buf.pos(x + width, y, 0.0D).color((topRight >> 16) & 0xFF, (topRight >> 8) & 0xFF, topRight & 0xFF, (topRight >> 24) & 0xFF).endVertex();
            buf.pos(x, y, 0.0D).color((topLeft >> 16) & 0xFF, (topLeft >> 8) & 0xFF, topLeft & 0xFF, (topLeft >> 24) & 0xFF).endVertex();
            tess.draw();
        } finally {
            GlStateManager.shadeModel(GL11.GL_FLAT);
            restoreSolidState();
        }
    }

    private static void addPosQuad(BufferBuilder buf, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        buf.pos(x, y + h, 0.0D).endVertex();
        buf.pos(x + w, y + h, 0.0D).endVertex();
        buf.pos(x + w, y, 0.0D).endVertex();
        buf.pos(x, y, 0.0D).endVertex();
    }
}
