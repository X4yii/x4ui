package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

public class GuiModelRender extends GuiComponent {
    private EntityLivingBase entity;
    private ItemStack itemStack;
    private float scale = 30f;
    private float rotationX = 0f;
    private float rotationY = 0f;
    private float rotationZ = 0f;
    private float offsetX = 0f;
    private float offsetY = 0f;
    private float offsetZ = 0f;
    private boolean enableEntityAnimations = true;
    private boolean allowDragRotation = false;
    private boolean lookAtCursor = false;
    private boolean dragging = false;
    private int lastMouseX;
    private int lastMouseY;

    public GuiModelRender(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public static GuiModelRender of(EntityLivingBase entity, int width, int height) {
        return new GuiModelRender(0, 0, width, height).setEntity(entity);
    }

    public static GuiModelRender of(ItemStack itemStack, int width, int height) {
        return new GuiModelRender(0, 0, width, height).setItemStack(itemStack);
    }

    public GuiModelRender setEntity(EntityLivingBase entity) { this.entity = entity; this.itemStack = null; return this; }
    public GuiModelRender setItemStack(ItemStack itemStack) { this.itemStack = itemStack; this.entity = null; return this; }
    public GuiModelRender setScale(float scale) { this.scale = scale; return this; }
    public GuiModelRender setEnableEntityAnimations(boolean enable) { this.enableEntityAnimations = enable; return this; }
    public GuiModelRender setAllowDragRotation(boolean allow) { this.allowDragRotation = allow; return this; }
    public GuiModelRender setLookAtCursor(boolean lookAtCursor) { this.lookAtCursor = lookAtCursor; return this; }
    public GuiModelRender setRotation(float rx, float ry, float rz) { this.rotationX = rx; this.rotationY = ry; this.rotationZ = rz; return this; }
    public GuiModelRender setTranslation(float ox, float oy, float oz) { this.offsetX = ox; this.offsetY = oy; this.offsetZ = oz; return this; }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        int centerX = absX + width / 2;
        int centerY = absY + height / 2;
        if (itemStack != null && !itemStack.isEmpty()) {
            gfx.pushClip(absX, absY, width, height);
            try {
                gfx.renderCustom(client -> renderItemModel(gfx, client, centerX, centerY));
            } finally {
                gfx.popClip();
            }
            return;
        }
        if (entity != null) {
            int entityBaseY = absY + Math.round(height * 0.92f);
            gfx.pushClip(absX, absY, width, height);
            try {
                gfx.renderCustom(client -> renderEntityModel(gfx, client, centerX, entityBaseY, mouseX, mouseY, partialTicks));
            } finally {
                gfx.popClip();
            }
        }
    }

    private void renderItemModel(IGraphics gfx, Minecraft client, int centerX, int centerY) {
        if (client == null) return;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            gfx.clearDepthBuffer();
            GlStateManager.translate(centerX + offsetX, centerY + offsetY, offsetZ);
            float itemScale = scale / 16.0f;
            GlStateManager.scale(itemScale, itemScale, itemScale);
            if (rotationX != 0.0f) GlStateManager.rotate(rotationX, 1.0f, 0.0f, 0.0f);
            if (rotationY != 0.0f) GlStateManager.rotate(rotationY, 0.0f, 1.0f, 0.0f);
            if (rotationZ != 0.0f) GlStateManager.rotate(rotationZ, 0.0f, 0.0f, 1.0f);
            RenderHelper.enableGUIStandardItemLighting();
            client.getRenderItem().renderItemAndEffectIntoGUI(itemStack, -8, -8);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        }
    }

    private void renderEntityModel(IGraphics gfx, Minecraft client, int centerX, int centerY, int mouseX, int mouseY, float partialTicks) {
        if (client == null || entity == null || entity.world == null) return;
        RenderManager rendermanager = client.getRenderManager();
        if (rendermanager == null || rendermanager.renderViewEntity == null) return;
        float f = entity.renderYawOffset;
        float fp = entity.prevRenderYawOffset;
        float f1 = entity.rotationYaw;
        float f1p = entity.prevRotationYaw;
        float f2 = entity.rotationPitch;
        float f2p = entity.prevRotationPitch;
        float f3 = entity.prevRotationYawHead;
        float f4 = entity.rotationYawHead;
        float prevViewY = rendermanager.playerViewY;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            gfx.clearDepthBuffer();
            GlStateManager.enableRescaleNormal();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.translate(centerX + offsetX, centerY + offsetY, 50.0F + offsetZ);
            GlStateManager.scale(-scale, scale, scale);
            GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
            if (lookAtCursor && !dragging) {
                float mouseRelX = (float) centerX - mouseX;
                float mouseRelY = (float) centerY - (scale * entity.getEyeHeight()) - mouseY;
                GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
                RenderHelper.enableStandardItemLighting();
                GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(-((float) Math.atan(mouseRelY / 40.0F)) * 20.0F, 1.0F, 0.0F, 0.0F);
                entity.renderYawOffset = (float) Math.atan(mouseRelX / 40.0F) * 20.0F;
                entity.prevRenderYawOffset = entity.renderYawOffset;
                entity.rotationYaw = (float) Math.atan(mouseRelX / 40.0F) * 40.0F;
                entity.prevRotationYaw = entity.rotationYaw;
                entity.rotationPitch = -((float) Math.atan(mouseRelY / 40.0F)) * 20.0F;
                entity.prevRotationPitch = entity.rotationPitch;
                entity.rotationYawHead = entity.rotationYaw;
                entity.prevRotationYawHead = entity.rotationYaw;
            } else {
                GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
                RenderHelper.enableStandardItemLighting();
                GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
            }
            GlStateManager.rotate(rotationX, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(rotationY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(rotationZ, 0.0F, 0.0F, 1.0F);
            if (!enableEntityAnimations && !lookAtCursor) {
                entity.renderYawOffset = 0;
                entity.prevRenderYawOffset = 0;
                entity.rotationYaw = 0;
                entity.prevRotationYaw = 0;
                entity.rotationPitch = 0;
                entity.prevRotationPitch = 0;
                entity.rotationYawHead = 0;
                entity.prevRotationYawHead = 0;
            }
            rendermanager.setPlayerViewY(180.0F);
            rendermanager.setRenderShadow(false);
            rendermanager.renderEntity(entity, 0.0D, 0.0D, 0.0D, 0.0F, enableEntityAnimations ? partialTicks : 1.0F, false);
        } finally {
            rendermanager.setRenderShadow(true);
            rendermanager.setPlayerViewY(prevViewY);
            entity.renderYawOffset = f;
            entity.prevRenderYawOffset = fp;
            entity.rotationYaw = f1;
            entity.prevRotationYaw = f1p;
            entity.rotationPitch = f2;
            entity.prevRotationPitch = f2p;
            entity.prevRotationYawHead = f3;
            entity.rotationYawHead = f4;
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableColorMaterial();
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.disableTexture2D();
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.disableDepth();
        }
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (super.onMouseClick(mouseX, mouseY, mouseButton)) return true;
        if (allowDragRotation && isMouseOver(mouseX, mouseY) && mouseButton == 0) {
            dragging = true;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            captureDrag();
            return true;
        }
        return false;
    }

    @Override
    public boolean onMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (!visible || !enabled) return false;
        if (dragging && allowDragRotation && clickedMouseButton == 0) {
            int dx = mouseX - lastMouseX;
            int dy = mouseY - lastMouseY;
            rotationY -= dx * 0.5f;
            rotationX += dy * 0.5f;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }
        return super.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    public boolean onMouseRelease(int mouseX, int mouseY, int state) {
        if (dragging && state == 0) {
            dragging = false;
            releaseDrag();
            return true;
        }
        return super.onMouseRelease(mouseX, mouseY, state);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        this.entity = null;
        this.itemStack = null;
    }
}
