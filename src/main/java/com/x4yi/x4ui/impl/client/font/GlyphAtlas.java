package com.x4yi.x4ui.impl.client.font;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

final class GlyphAtlas {
    private final GlyphData[] glyphs = new GlyphData[FontConfig.MAX_GLYPH_CODEPOINT];
    private BufferedImage atlasImage;
    private DynamicTexture dynamicTexture;
    private int textureId = -1;
    private boolean disposed = false;

    GlyphAtlas(Font awtFont, float displayHeight, boolean antiAlias) {
        bake(awtFont, displayHeight, antiAlias);
    }

    private void bake(Font awtFont, float displayHeight, boolean antiAlias) {
        float rasterSize = Math.max(FontConfig.MIN_RASTER_SIZE,
                Math.min(FontConfig.MAX_RASTER_SIZE, displayHeight * FontConfig.RASTER_SCALE_MULTIPLIER));
        Font rasterFont = awtFont.deriveFont(rasterSize);
        int atlasSize = FontConfig.ATLAS_SIZE;
        this.atlasImage = new BufferedImage(atlasSize, atlasSize, BufferedImage.TYPE_INT_ARGB);
        atlasImage.setRGB(0, 0, 0xFFFFFFFF);
        Graphics2D g2d = atlasImage.createGraphics();
        try {
            if (antiAlias) {
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            }
            g2d.setFont(rasterFont);
            FontMetrics fm = g2d.getFontMetrics();
            int fontAscent = fm.getAscent();
            int fontHeight = Math.max(1, fm.getHeight());
            float scale = displayHeight / fontHeight;
            int cellHeight = fontHeight + FontConfig.GLYPH_PADDING;
            int cellAscent = fontAscent + 2;
            int currentX = 2;
            int currentY = 2;
            for (int c = 0; c < FontConfig.MAX_GLYPH_CODEPOINT; c++) {
                if (c < 32) {
                    glyphs[c] = new GlyphData((char) c, 0, Math.round(displayHeight), 0, 0, 0, 0, 0, 0);
                    continue;
                }
                int charW = fm.charWidth(c);
                int cellWidth = Math.max(1, charW) + FontConfig.GLYPH_PADDING;
                if (currentX + cellWidth >= atlasSize - 2) {
                    currentX = 2;
                    currentY += cellHeight + 2;
                }
                if (currentY + cellHeight >= atlasSize - 2) {
                    glyphs[c] = null;
                    continue;
                }
                g2d.setColor(Color.WHITE);
                g2d.drawString(String.valueOf((char) c), currentX + 2, currentY + cellAscent);
                float u1 = (float) currentX / atlasSize;
                float v1 = (float) currentY / atlasSize;
                float u2 = (float) (currentX + cellWidth) / atlasSize;
                float v2 = (float) (currentY + cellHeight) / atlasSize;
                int adv = Math.max(1, Math.round(charW * scale));
                int renderW = Math.round(cellWidth * scale);
                int renderH = Math.round(cellHeight * scale);
                glyphs[c] = new GlyphData((char) c, adv, Math.round(displayHeight), u1, v1, u2, v2, renderW, renderH);
                currentX += cellWidth + 2;
            }
        } finally {
            g2d.dispose();
        }
    }

    synchronized int ensureTextureUploaded() {
        if (disposed) return -1;
        if (textureId == -1 && atlasImage != null) {
            this.dynamicTexture = new DynamicTexture(atlasImage);
            this.textureId = dynamicTexture.getGlTextureId();
            GlStateManager.bindTexture(textureId);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            this.atlasImage = null;
        }
        return textureId;
    }

    GlyphData getGlyph(char c) {
        return c < FontConfig.MAX_GLYPH_CODEPOINT ? glyphs[c] : null;
    }

    void dispose() {
        final int id;
        synchronized (this) {
            this.disposed = true;
            id = this.textureId;
            this.textureId = -1;
            this.dynamicTexture = null;
            this.atlasImage = null;
        }
        if (id != -1) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null) {
                if (mc.isCallingFromMinecraftThread()) {
                    GlStateManager.deleteTexture(id);
                } else {
                    mc.addScheduledTask(() -> GlStateManager.deleteTexture(id));
                }
            }
        }
    }
}
