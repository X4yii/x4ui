package com.x4yi.x4ui.impl.client.gui;

import com.x4yi.x4ui.client.gui.utils.Insets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

final class GLTextureRenderer {
    private static final FloatBuffer PERSPECTIVE_BUF = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private static final float[][] PANORAMA_JITTER = new float[][] {
            { 0.0f, 0.0f },
            { 0.55f, 0.35f },
            { -0.55f, 0.35f },
            { 0.35f, -0.55f },
            { -0.35f, -0.55f }
    };

    private GLTextureRenderer() {}

    static void drawTextureRegion(Minecraft mc, GLStateStack state, ResourceLocation texture, int x, int y, int width, int height, float u, float v, float uWidth, float vHeight, int texWidth, int texHeight) {
        if (mc == null || texture == null || width <= 0 || height <= 0 || texWidth <= 0 || texHeight <= 0) return;
        mc.getTextureManager().bindTexture(texture);
        state.resetColor();
        float minU = u / (float) texWidth;
        float maxU = (u + uWidth) / (float) texWidth;
        float minV = v / (float) texHeight;
        float maxV = (v + vHeight) / (float) texHeight;
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        addQuad(buf, x, y, x + width, y + height, minU, minV, maxU, maxV);
        tess.draw();
    }

    static void drawNineSlice(Minecraft mc, GLStateStack state, ResourceLocation texture, int x, int y, int width, int height, Insets textureInsets, Insets borderInsets, int texWidth, int texHeight, boolean fillCenter) {
        drawNineSliceInternal(mc, state, texture, x, y, width, height, 0.0f, 0.0f, texWidth, texHeight, textureInsets, borderInsets, texWidth, texHeight, fillCenter);
    }

    static void drawNineSliceRegion(Minecraft mc, GLStateStack state, ResourceLocation texture, int x, int y, int width, int height, float u, float v, float uWidth, float vHeight, Insets sliceInsets, int texWidth, int texHeight) {
        drawNineSliceInternal(mc, state, texture, x, y, width, height, u, v, uWidth, vHeight, sliceInsets, sliceInsets, texWidth, texHeight, true);
    }

    private static void drawNineSliceInternal(Minecraft mc, GLStateStack state, ResourceLocation texture, int x, int y, int width, int height, float u, float v, float uWidth, float vHeight, Insets textureInsets, Insets borderInsets, int texWidth, int texHeight, boolean fillCenter) {
        if (mc == null || texture == null || width <= 0 || height <= 0 || texWidth <= 0 || texHeight <= 0 || uWidth <= 0.0f || vHeight <= 0.0f) return;
        if (textureInsets == null) textureInsets = Insets.ZERO;
        if (borderInsets == null) borderInsets = textureInsets;
        mc.getTextureManager().bindTexture(texture);
        state.resetColor();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        int bLeft = Math.max(0, borderInsets.left);
        int bRight = Math.max(0, borderInsets.right);
        int bTop = Math.max(0, borderInsets.top);
        int bBottom = Math.max(0, borderInsets.bottom);
        int totalBorderW = bLeft + bRight;
        if (totalBorderW > width && totalBorderW > 0) {
            float scaleX = (float) width / totalBorderW;
            bLeft = Math.round(bLeft * scaleX);
            bRight = width - bLeft;
        }
        int totalBorderH = bTop + bBottom;
        if (totalBorderH > height && totalBorderH > 0) {
            float scaleY = (float) height / totalBorderH;
            bTop = Math.round(bTop * scaleY);
            bBottom = height - bTop;
        }
        int x0 = x, x1 = x + bLeft, x2 = x + width - bRight, x3 = x + width;
        int y0 = y, y1 = y + bTop, y2 = y + height - bBottom, y3 = y + height;

        float tLeft = Math.min(textureInsets.left, uWidth);
        float tRight = Math.min(textureInsets.right, uWidth - tLeft);
        float tTop = Math.min(textureInsets.top, vHeight);
        float tBottom = Math.min(textureInsets.bottom, vHeight - tTop);

        float u0 = u / texWidth;
        float u1 = (u + tLeft) / texWidth;
        float u2 = (u + uWidth - tRight) / texWidth;
        float u3 = (u + uWidth) / texWidth;
        float v0 = v / texHeight;
        float v1 = (v + tTop) / texHeight;
        float v2 = (v + vHeight - tBottom) / texHeight;
        float v3 = (v + vHeight) / texHeight;

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        addQuad(buf, x0, y0, x1, y1, u0, v0, u1, v1);
        addQuad(buf, x2, y0, x3, y1, u2, v0, u3, v1);
        addQuad(buf, x0, y2, x1, y3, u0, v2, u1, v3);
        addQuad(buf, x2, y2, x3, y3, u2, v2, u3, v3);
        addQuad(buf, x1, y0, x2, y1, u1, v0, u2, v1);
        addQuad(buf, x1, y2, x2, y3, u1, v2, u2, v3);
        addQuad(buf, x0, y1, x1, y2, u0, v1, u1, v2);
        addQuad(buf, x2, y1, x3, y2, u2, v1, u3, v2);
        if (fillCenter) {
            addQuad(buf, x1, y1, x2, y2, u1, v1, u2, v2);
        }
        tess.draw();
    }

    static void drawTiledTexture(Minecraft mc, GLStateStack state, ResourceLocation texture, int x, int y, int width, int height, int tileWidth, int tileHeight, int tintArgb) {
        if (mc == null || texture == null || width <= 0 || height <= 0 || tileWidth <= 0 || tileHeight <= 0) return;
        mc.getTextureManager().bindTexture(texture);
        int finalColor = state.applyTintAndAlpha(tintArgb);
        int a = (finalColor >> 24) & 0xFF;
        int r = (finalColor >> 16) & 0xFF;
        int g = (finalColor >> 8) & 0xFF;
        int b = finalColor & 0xFF;
        float maxU = (float) width / tileWidth;
        float maxV = (float) height / tileHeight;
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        buf.pos(x, y + height, 0.0D).tex(0.0D, maxV).color(r, g, b, a).endVertex();
        buf.pos(x + width, y + height, 0.0D).tex(maxU, maxV).color(r, g, b, a).endVertex();
        buf.pos(x + width, y, 0.0D).tex(maxU, 0.0D).color(r, g, b, a).endVertex();
        buf.pos(x, y, 0.0D).tex(0.0D, 0.0D).color(r, g, b, a).endVertex();
        tess.draw();
    }

    static void drawCubemapPanorama(Minecraft mc, GLStateStack state, ResourceLocation[] faces, int x, int y, int width, int height, float yawDegrees, float pitchDegrees, float fovDegrees) {
        if (mc == null || faces == null || faces.length < 6 || width <= 0 || height <= 0) return;
        float clampedFov = Math.max(20.0f, Math.min(140.0f, fovDegrees));
        float aspect = (float) width / (float) height;
        float f = 1.0f / (float) Math.tan(Math.toRadians(clampedFov) * 0.5);
        float zNear = 0.05f;
        float zFar = 10.0f;
        PERSPECTIVE_BUF.clear();
        PERSPECTIVE_BUF.put(f / aspect).put(0.0f).put(0.0f).put(0.0f);
        PERSPECTIVE_BUF.put(0.0f).put(f).put(0.0f).put(0.0f);
        PERSPECTIVE_BUF.put(0.0f).put(0.0f).put((zFar + zNear) / (zNear - zFar)).put(-1.0f);
        PERSPECTIVE_BUF.put(0.0f).put(0.0f).put((2.0f * zFar * zNear) / (zNear - zFar)).put(0.0f);
        PERSPECTIVE_BUF.flip();

        int scale = GLGraphics.getScaleFactor(mc);
        int vx = Math.max(0, x * scale);
        int vw = Math.max(1, width * scale);
        int vh = Math.max(1, height * scale);
        int vy = Math.max(0, mc.displayHeight - (y + height) * scale);
        boolean customViewport = vx != 0 || vy != 0 || vw != mc.displayWidth || vh != mc.displayHeight;

        state.pushClip(mc, x, y, width, height);
        if (customViewport) {
            GlStateManager.viewport(vx, vy, vw, vh);
        }
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.multMatrix(PERSPECTIVE_BUF);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        for (int face = 0; face < 6; face++) {
            ResourceLocation tex = faces[face];
            if (tex == null) continue;
            mc.getTextureManager().bindTexture(tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        }
        try {
            GlStateManager.rotate(180.0f, 1.0f, 0.0f, 0.0f);
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            for (int pass = 0; pass < PANORAMA_JITTER.length; pass++) {
                float passAlpha = 1.0f / (pass + 1);
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.rotate(pitchDegrees + PANORAMA_JITTER[pass][1], 1.0f, 0.0f, 0.0f);
                    GlStateManager.rotate(yawDegrees + PANORAMA_JITTER[pass][0], 0.0f, 1.0f, 0.0f);
                    state.setColor(1.0f, 1.0f, 1.0f, passAlpha);
                    for (int face = 0; face < 6; face++) {
                        ResourceLocation tex = faces[face];
                        if (tex == null) continue;
                        GlStateManager.pushMatrix();
                        try {
                            if (face == 1) GlStateManager.rotate(90.0f, 0.0f, 1.0f, 0.0f);
                            else if (face == 2) GlStateManager.rotate(180.0f, 0.0f, 1.0f, 0.0f);
                            else if (face == 3) GlStateManager.rotate(-90.0f, 0.0f, 1.0f, 0.0f);
                            else if (face == 4) GlStateManager.rotate(90.0f, 1.0f, 0.0f, 0.0f);
                            else if (face == 5) GlStateManager.rotate(-90.0f, 1.0f, 0.0f, 0.0f);
                            mc.getTextureManager().bindTexture(tex);
                            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
                            buf.pos(-1.0D, -1.0D, 1.0D).tex(0.0D, 0.0D).endVertex();
                            buf.pos(1.0D, -1.0D, 1.0D).tex(1.0D, 0.0D).endVertex();
                            buf.pos(1.0D, 1.0D, 1.0D).tex(1.0D, 1.0D).endVertex();
                            buf.pos(-1.0D, 1.0D, 1.0D).tex(0.0D, 1.0D).endVertex();
                            tess.draw();
                        } finally {
                            GlStateManager.popMatrix();
                        }
                    }
                } finally {
                    GlStateManager.popMatrix();
                }
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.enableAlpha();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            if (customViewport) {
                GlStateManager.viewport(0, 0, mc.displayWidth, mc.displayHeight);
            }
            state.popClip(mc);
            state.resetColor();
        }
    }

    static int createBgraTexture(int width, int height) {
        int texId = GlStateManager.generateTexture();
        GlStateManager.bindTexture(texId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        return texId;
    }

    static void uploadBgraSubImage(int textureId, int width, int height, ByteBuffer buffer) {
        if (textureId == -1 || buffer == null) return;
        GlStateManager.bindTexture(textureId);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        buffer.position(0);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, buffer);
    }

    static void uploadBgraSubImage(int textureId, int width, int height, IntBuffer buffer) {
        if (textureId == -1 || buffer == null) return;
        GlStateManager.bindTexture(textureId);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        buffer.position(0);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, buffer);
    }

    static void drawRawTexture(GLStateStack state, int textureId, int x, int y, int width, int height) {
        if (textureId <= 0 || width <= 0 || height <= 0) return;
        GlStateManager.bindTexture(textureId);
        state.resetColor();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        addQuad(buf, x, y, x + width, y + height, 0.0f, 0.0f, 1.0f, 1.0f);
        tess.draw();
    }

    static void deleteTexture(int textureId) {
        if (textureId > 0) {
            GlStateManager.deleteTexture(textureId);
        }
    }

    private static void addQuad(BufferBuilder buf, int xA, int yA, int xB, int yB, float uA, float vA, float uB, float vB) {
        if (xA >= xB || yA >= yB) return;
        buf.pos(xA, yB, 0.0D).tex(uA, vB).endVertex();
        buf.pos(xB, yB, 0.0D).tex(uB, vB).endVertex();
        buf.pos(xB, yA, 0.0D).tex(uB, vA).endVertex();
        buf.pos(xA, yA, 0.0D).tex(uA, vA).endVertex();
    }
}
