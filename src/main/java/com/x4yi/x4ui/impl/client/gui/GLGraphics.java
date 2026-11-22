package com.x4yi.x4ui.impl.client.gui;

import com.x4yi.x4ui.api.client.font.IFont;
import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.utils.BorderSides;
import com.x4yi.x4ui.client.gui.utils.CornerRadii;
import com.x4yi.x4ui.client.gui.utils.Insets;
import com.x4yi.x4ui.impl.client.font.VanillaFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public class GLGraphics implements IGraphics {
    public static final GLGraphics INSTANCE = new GLGraphics();
    private final GLStateStack state = new GLStateStack();

    private Minecraft getMc() {
        return Minecraft.getMinecraft();
    }

    public static int getScaleFactor(Minecraft mc) {
        if (mc == null || mc.displayWidth <= 0 || mc.displayHeight <= 0) return 1;
        int scale = (mc.gameSettings != null) ? mc.gameSettings.guiScale : 0;
        if (scale == 0) scale = 1000;
        int factor = 1;
        while (factor < scale && mc.displayWidth / (factor + 1) >= 320 && mc.displayHeight / (factor + 1) >= 240) {
            factor++;
        }
        if (mc.isUnicode() && factor % 2 != 0 && factor != 1) {
            factor--;
        }
        return factor;
    }

    public void reset() { state.reset(); }
    @Override public void save() { state.save(); }
    @Override public void restore() { state.restore(); }
    @Override public void translate(float x, float y) { state.translate(x, y); }
    @Override public void scale(float sx, float sy) { state.scale(sx, sy); }
    @Override public void scale(float sx, float sy, float originX, float originY) { state.scale(sx, sy, originX, originY); }

    @Override
    public void rotate(float angleDegrees) {
        GlStateManager.rotate(angleDegrees, 0.0f, 0.0f, 1.0f);
    }

    @Override
    public void rotate(float angleDegrees, float originX, float originY) {
        translate(originX, originY);
        GlStateManager.rotate(angleDegrees, 0.0f, 0.0f, 1.0f);
        translate(-originX, -originY);
    }

    @Override public void setColor(int argb) { state.setColor(argb); }
    @Override public void setColor(float r, float g, float b, float a) { state.setColor(r, g, b, a); }
    @Override public void setAlpha(float alpha) { state.currentAlpha = alpha; }
    @Override public void pushAlpha(float alpha) { save(); state.currentAlpha *= alpha; }
    @Override public void popAlpha() { restore(); }
    @Override public void pushColorTint(int argb) { save(); state.currentColorTint = GLStateStack.multiplyColors(state.currentColorTint, argb); }
    @Override public void popColorTint() { restore(); }
    @Override public void resetColor() { state.resetColor(); }

    @Override
    public void drawRect(int x, int y, int width, int height, int argb) {
        GLPrimitiveRenderer.drawRect(x, y, width, height, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawRoundedRect(int x, int y, int width, int height, int radius, int argb) {
        drawRoundedRect(x, y, width, height, CornerRadii.all(radius), argb);
    }

    @Override
    public void drawRoundedRect(int x, int y, int width, int height, CornerRadii radii, int argb) {
        GLPrimitiveRenderer.drawRoundedRect(x, y, width, height, radii, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawBorder(int x, int y, int width, int height, int borderWidth, int argb) {
        drawBorder(x, y, width, height, borderWidth, BorderSides.ALL, argb);
    }

    @Override
    public void drawBorder(int x, int y, int width, int height, int borderWidth, int borderSides, int argb) {
        GLPrimitiveRenderer.drawBorder(x, y, width, height, borderWidth, borderSides, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawRoundedBorder(int x, int y, int width, int height, int radius, int borderWidth, int argb) {
        drawRoundedBorder(x, y, width, height, CornerRadii.all(radius), borderWidth, BorderSides.ALL, argb);
    }

    @Override
    public void drawRoundedBorder(int x, int y, int width, int height, CornerRadii radii, int borderWidth, int borderSides, int argb) {
        GLPrimitiveRenderer.drawRoundedBorder(x, y, width, height, radii, borderWidth, borderSides, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawLine(float x1, float y1, float x2, float y2, float thickness, int argb) {
        GLPrimitiveRenderer.drawLine(x1, y1, x2, y2, thickness, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawCircle(float centerX, float centerY, float radius, int argb) {
        GLPrimitiveRenderer.drawCircle(centerX, centerY, radius, state.applyTintAndAlpha(argb));
    }

    @Override
    public void drawGradient(int x, int y, int width, int height, int colorTop, int colorBottom) {
        drawGradient4Corners(x, y, width, height, colorTop, colorTop, colorBottom, colorBottom);
    }

    @Override
    public void drawGradientHorizontal(int x, int y, int width, int height, int colorLeft, int colorRight) {
        drawGradient4Corners(x, y, width, height, colorLeft, colorRight, colorLeft, colorRight);
    }

    @Override
    public void drawGradient4Corners(int x, int y, int width, int height, int topLeft, int topRight, int bottomLeft, int bottomRight) {
        GLPrimitiveRenderer.drawGradient4Corners(x, y, width, height,
                state.applyTintAndAlpha(topLeft), state.applyTintAndAlpha(topRight),
                state.applyTintAndAlpha(bottomLeft), state.applyTintAndAlpha(bottomRight));
    }

    @Override
    public void drawTexture(ResourceLocation texture, int x, int y, int width, int height) {
        drawTextureRegion(texture, x, y, width, height, 0.0f, 0.0f, width, height, width, height);
    }

    @Override
    public void drawTextureRegion(ResourceLocation texture, int x, int y, int width, int height, float u, float v, float uWidth, float vHeight, int texWidth, int texHeight) {
        GLTextureRenderer.drawTextureRegion(getMc(), state, texture, x, y, width, height, u, v, uWidth, vHeight, texWidth, texHeight);
    }

    @Override
    public void drawNineSlice(ResourceLocation texture, int x, int y, int width, int height, Insets sliceInsets, int texWidth, int texHeight) {
        drawNineSlice(texture, x, y, width, height, sliceInsets, sliceInsets, texWidth, texHeight, true);
    }

    @Override
    public void drawNineSlice(ResourceLocation texture, int x, int y, int width, int height, Insets textureInsets, Insets borderInsets, int texWidth, int texHeight, boolean fillCenter) {
        GLTextureRenderer.drawNineSlice(getMc(), state, texture, x, y, width, height, textureInsets, borderInsets, texWidth, texHeight, fillCenter);
    }

    @Override
    public void drawNineSliceRegion(ResourceLocation texture, int x, int y, int width, int height, float u, float v, float uWidth, float vHeight, Insets sliceInsets, int texWidth, int texHeight) {
        GLTextureRenderer.drawNineSliceRegion(getMc(), state, texture, x, y, width, height, u, v, uWidth, vHeight, sliceInsets, texWidth, texHeight);
    }

    @Override
    public void drawTiledTexture(ResourceLocation texture, int x, int y, int width, int height, int tileWidth, int tileHeight, int tintArgb) {
        GLTextureRenderer.drawTiledTexture(getMc(), state, texture, x, y, width, height, tileWidth, tileHeight, tintArgb);
    }

    @Override
    public void drawCubemapPanorama(ResourceLocation[] faces, int x, int y, int width, int height, float yawDegrees, float pitchDegrees, float fovDegrees) {
        GLTextureRenderer.drawCubemapPanorama(getMc(), state, faces, x, y, width, height, yawDegrees, pitchDegrees, fovDegrees);
    }

    @Override public void setFont(IFont font) { state.activeFont = font != null ? font : VanillaFont.INSTANCE; }
    @Override public IFont getFont() { return state.activeFont; }
    @Override public void resetFont() { state.activeFont = VanillaFont.INSTANCE; }

    @Override
    public int drawString(String text, float x, float y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return 0;
        return state.activeFont.draw(text, x, y, state.applyTintAndAlpha(color), shadow);
    }

    @Override
    public int drawStringCentered(String text, float centerX, float y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return 0;
        return drawString(text, centerX - getStringWidth(text) / 2.0f, y, color, shadow);
    }

    @Override
    public int drawStringRightAligned(String text, float rightX, float y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return 0;
        return drawString(text, rightX - getStringWidth(text), y, color, shadow);
    }

    @Override
    public void drawSplitString(String text, float x, float y, int wrapWidth, int color, boolean shadow) {
        if (text == null || text.isEmpty()) return;
        state.activeFont.drawSplit(text, x, y, wrapWidth, state.applyTintAndAlpha(color), shadow);
    }

    @Override public int getStringWidth(String text) { return state.activeFont.getWidth(text); }
    @Override public int getFontHeight() { return state.activeFont.getHeight(); }
    @Override public String trimStringToWidth(String text, int width) { return state.activeFont.trimStringToWidth(text, width); }

    @Override public void pushClip(int x, int y, int width, int height) { state.pushClip(getMc(), x, y, width, height); }
    @Override public void popClip() { state.popClip(getMc()); }
    public void clearClip() { state.clearClip(); }
    @Override public boolean isClipped(int x, int y, int width, int height) { return state.isClipped(x, y, width, height); }

    @Override
    public void drawItemStack(ItemStack stack, int x, int y) {
        drawItemStackWithOverlay(stack, x, y, null);
    }

    @Override
    public void drawItemStackWithOverlay(ItemStack stack, int x, int y, @Nullable String altText) {
        Minecraft mc = getMc();
        if (mc == null || stack == null || stack.isEmpty()) return;
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        try {
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
            mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, stack, x, y, altText);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableDepth();
            resetColor();
        }
    }

    @Override
    public void renderCustom(Consumer<Minecraft> customRenderer) {
        Minecraft mc = getMc();
        if (customRenderer == null) return;
        GlStateManager.pushMatrix();
        try {
            customRenderer.accept(mc);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.enableTexture2D();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            resetColor();
        }
    }

    @Override
    public void clearDepthBuffer() {
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
    }

    @Override public int createBgraTexture(int width, int height) { return GLTextureRenderer.createBgraTexture(width, height); }
    @Override public void uploadBgraSubImage(int textureId, int width, int height, ByteBuffer buffer) { GLTextureRenderer.uploadBgraSubImage(textureId, width, height, buffer); }
    @Override public void uploadBgraSubImage(int textureId, int width, int height, IntBuffer buffer) { GLTextureRenderer.uploadBgraSubImage(textureId, width, height, buffer); }
    @Override public void drawRawTexture(int textureId, int x, int y, int width, int height) { GLTextureRenderer.drawRawTexture(state, textureId, x, y, width, height); }
    @Override public void deleteTexture(int textureId) { GLTextureRenderer.deleteTexture(textureId); }
}
