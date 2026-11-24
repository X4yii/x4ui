package com.x4yi.x4ui.impl.client.font;

import com.x4yi.x4ui.api.client.font.IFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class TrueTypeFont implements IFont {
    private final String name;
    private final float displayHeight;
    private final GlyphAtlas atlas;
    private final Map<String, Integer> widthCache = new LinkedHashMap<String, Integer>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            return size() > FontConfig.WIDTH_CACHE_MAX_SIZE;
        }
    };
    private static final int[] COLOR_CODES = new int[32];

    static {
        for (int i = 0; i < 32; ++i) {
            int j = (i >> 3 & 1) * 85;
            int r = (i >> 2 & 1) * 170 + j;
            int g = (i >> 1 & 1) * 170 + j;
            int b = (i & 1) * 170 + j;
            if (i == 6) r += 85;
            if (i >= 16) {
                r /= 4;
                g /= 4;
                b /= 4;
            }
            COLOR_CODES[i] = (r & 255) << 16 | (g & 255) << 8 | (b & 255);
        }
    }

    public TrueTypeFont(String name, Font awtFont, float displayHeight, boolean antiAlias) {
        this.name = name;
        this.displayHeight = Math.max(4.0f, displayHeight);
        this.atlas = new GlyphAtlas(awtFont, this.displayHeight, antiAlias);
    }

    @Override public String getName() { return name; }
    @Override public int getHeight() { return Math.round(displayHeight); }

    @Override
    public int getWidth(String text) {
        if (text == null || text.isEmpty()) return 0;
        synchronized (widthCache) {
            Integer cached = widthCache.get(text);
            if (cached != null) return cached;
        }
        int width = 0;
        boolean bold = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                i++;
                if (code == 'l') {
                    bold = true;
                } else if (code == 'r' || (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')) {
                    bold = false;
                }
                continue;
            }
            GlyphData glyph = atlas.getGlyph(c);
            if (glyph != null) {
                width += glyph.width + (bold ? 1 : 0);
            } else {
                width += VanillaFont.INSTANCE.getWidth(String.valueOf(c));
            }
        }
        if (text.length() <= 256) {
            synchronized (widthCache) {
                widthCache.put(text, width);
            }
        }
        return width;
    }

    @Override
    public int draw(String text, float x, float y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return 0;
        if (Minecraft.getMinecraft() == null) {
            return getWidth(text);
        }
        int textureId = atlas.ensureTextureUploaded();
        if (textureId == -1) {
            return VanillaFont.INSTANCE.draw(text, x, y, color, shadow);
        }
        int normalizedColor = (color & 0xFC000000) == 0 ? (color | 0xFF000000) : color;
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.bindTexture(textureId);
        if (shadow) {
            float off = Math.max(0.5f, displayHeight * FontConfig.SHADOW_OFFSET_FACTOR);
            renderPass(text, x + off, y + off, normalizedColor, true, textureId);
        }
        float endX = renderPass(text, x, y, normalizedColor, false, textureId);
        GlStateManager.resetColor();
        return Math.round(endX - x);
    }

    private float renderPass(String text, float x, float y, int initialColor, boolean isShadow, int textureId) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        int currentColor = isShadow ? (((initialColor & 0xFCFCFC) >> 2) | (initialColor & 0xFF000000)) : initialColor;
        boolean bold = false;
        boolean italic = false;
        boolean underline = false;
        boolean strikethrough = false;
        float currentX = x;
        float underlineStartX = x;
        float strikeStartX = x;
        float a = ((currentColor >> 24) & 0xFF) / 255.0f;
        float r = ((currentColor >> 16) & 0xFF) / 255.0f;
        float g = ((currentColor >> 8) & 0xFF) / 255.0f;
        float b = (currentColor & 0xFF) / 255.0f;
        float uPixel = 0.5f / FontConfig.ATLAS_SIZE;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                i++;
                if ((code >= '0' && code <= '9') || (code >= 'a' && code <= 'f') || code == 'r') {
                    flushDecorations(buffer, underline, strikethrough, underlineStartX, strikeStartX, currentX, y, uPixel, r, g, b, a);
                    if (code == 'r') {
                        currentColor = isShadow ? (((initialColor & 0xFCFCFC) >> 2) | (initialColor & 0xFF000000)) : initialColor;
                    } else {
                        int idx = (code <= '9') ? (code - '0') : (code - 'a' + 10);
                        int rgb = isShadow ? COLOR_CODES[idx + 16] : COLOR_CODES[idx];
                        currentColor = (initialColor & 0xFF000000) | (rgb & 0x00FFFFFF);
                    }
                    a = ((currentColor >> 24) & 0xFF) / 255.0f;
                    r = ((currentColor >> 16) & 0xFF) / 255.0f;
                    g = ((currentColor >> 8) & 0xFF) / 255.0f;
                    b = (currentColor & 0xFF) / 255.0f;
                    bold = false; italic = false; underline = false; strikethrough = false;
                } else if (code == 'l') {
                    bold = true;
                } else if (code == 'o') {
                    italic = true;
                } else if (code == 'n') {
                    if (!underline) {
                        underline = true;
                        underlineStartX = currentX;
                    }
                } else if (code == 'm') {
                    if (!strikethrough) {
                        strikethrough = true;
                        strikeStartX = currentX;
                    }
                }
                continue;
            }
            GlyphData glyph = atlas.getGlyph(c);
            if (glyph == null) {
                int runStart = i;
                int runEnd = i + 1;
                while (runEnd < text.length()) {
                    char nextC = text.charAt(runEnd);
                    if (nextC == '§' || atlas.getGlyph(nextC) != null) break;
                    runEnd++;
                }
                i = runEnd - 1;
                tessellator.draw();
                float advance = VanillaFont.INSTANCE.draw(text.substring(runStart, runEnd), currentX, y, currentColor, false);
                currentX += advance;
                GlStateManager.enableTexture2D();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
                GlStateManager.bindTexture(textureId);
                buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
                continue;
            }
            float x1 = currentX;
            float x2 = currentX + glyph.renderWidth;
            float y1 = y;
            float y2 = y + glyph.renderHeight;
            float italicOffset = italic ? (glyph.renderHeight * 0.2f) : 0.0f;
            addQuad(buffer, x1 + italicOffset, y1, x2 + italicOffset, y1, x2, y2, x1, y2, glyph.u1, glyph.v1, glyph.u2, glyph.v2, r, g, b, a);
            if (bold) {
                float boldOffset = 0.8f;
                addQuad(buffer, x1 + italicOffset + boldOffset, y1, x2 + italicOffset + boldOffset, y1, x2 + boldOffset, y2, x1 + boldOffset, y2, glyph.u1, glyph.v1, glyph.u2, glyph.v2, r, g, b, a);
            }
            currentX += glyph.width + (bold ? 1 : 0);
        }
        flushDecorations(buffer, underline, strikethrough, underlineStartX, strikeStartX, currentX, y, uPixel, r, g, b, a);
        tessellator.draw();
        return currentX;
    }

    private void flushDecorations(BufferBuilder buffer, boolean underline, boolean strikethrough,
                                  float underlineStartX, float strikeStartX, float endX, float y,
                                  float uPixel, float r, float g, float b, float a) {
        if (underline && endX > underlineStartX) {
            float lineY = y + displayHeight - 1;
            addQuad(buffer, underlineStartX, lineY, endX, lineY, endX, lineY + 1, underlineStartX, lineY + 1, uPixel, uPixel, uPixel, uPixel, r, g, b, a);
        }
        if (strikethrough && endX > strikeStartX) {
            float lineY = y + (displayHeight / 2.0f);
            addQuad(buffer, strikeStartX, lineY, endX, lineY, endX, lineY + 1, strikeStartX, lineY + 1, uPixel, uPixel, uPixel, uPixel, r, g, b, a);
        }
    }

    private void addQuad(BufferBuilder buffer, float xA, float yA, float xB, float yB, float xC, float yC, float xD, float yD,
                         float u1, float v1, float u2, float v2, float r, float g, float b, float a) {
        buffer.pos(xD, yD, 0.0).tex(u1, v2).color(r, g, b, a).endVertex();
        buffer.pos(xC, yC, 0.0).tex(u2, v2).color(r, g, b, a).endVertex();
        buffer.pos(xB, yB, 0.0).tex(u2, v1).color(r, g, b, a).endVertex();
        buffer.pos(xA, yA, 0.0).tex(u1, v1).color(r, g, b, a).endVertex();
    }

    @Override
    public String trimStringToWidth(String text, int width, boolean reverse) {
        if (text == null || text.isEmpty() || width <= 0) return "";
        int len = text.length();
        boolean[] boldAt = new boolean[len];
        boolean[] isFormatCode = new boolean[len];
        boolean bold = false;
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < len) {
                isFormatCode[i] = true;
                isFormatCode[i + 1] = true;
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (code == 'l') bold = true;
                else if (code == 'r' || (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f')) bold = false;
                i++;
                continue;
            }
            boldAt[i] = bold;
        }
        StringBuilder sb = new StringBuilder();
        int currentWidth = 0;
        if (!reverse) {
            for (int i = 0; i < len; i++) {
                char c = text.charAt(i);
                if (isFormatCode[i]) {
                    sb.append(c);
                    continue;
                }
                GlyphData glyph = atlas.getGlyph(c);
                int charW = glyph != null ? (glyph.width + (boldAt[i] ? 1 : 0)) : VanillaFont.INSTANCE.getWidth(String.valueOf(c));
                if (currentWidth + charW > width) break;
                currentWidth += charW;
                sb.append(c);
            }
            return sb.toString();
        }
        for (int i = len - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (isFormatCode[i]) {
                sb.append(c);
                continue;
            }
            GlyphData glyph = atlas.getGlyph(c);
            int charW = glyph != null ? (glyph.width + (boldAt[i] ? 1 : 0)) : VanillaFont.INSTANCE.getWidth(String.valueOf(c));
            if (currentWidth + charW > width) break;
            currentWidth += charW;
            sb.append(c);
        }
        return sb.reverse().toString();
    }

    public void dispose() {
        atlas.dispose();
    }
}
