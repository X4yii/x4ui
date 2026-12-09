package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import net.minecraft.util.ResourceLocation;

public class GuiPanorama extends GuiComponent {
    private static final ResourceLocation[] VANILLA_FACES = new ResourceLocation[] {
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_0.png"),
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_1.png"),
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_2.png"),
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_3.png"),
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_4.png"),
            new ResourceLocation("minecraft", "textures/gui/title/background/panorama_5.png")
    };

    private ResourceLocation[] faces;
    private float yaw = 0.0f;
    private float pitch = 10.0f;
    private float fov = 85.0f;
    private float rotationSpeed = 4.0f;
    private int overlayTopColor = 0x80FFFFFF;
    private int overlayBottomColor = 0x00FFFFFF;
    private int bottomShadeTopColor = 0x00000000;
    private int bottomShadeBottomColor = 0x80000000;
    private boolean drawOverlay = true;
    private boolean drawBottomShade = true;

    public GuiPanorama(int x, int y, int width, int height, ResourceLocation[] faces) {
        super(x, y, width, height);
        this.faces = (faces != null && faces.length >= 6) ? faces.clone() : VANILLA_FACES;
    }

    public static GuiPanorama vanilla() {
        GuiPanorama p = new GuiPanorama(0, 0, 0, 0, VANILLA_FACES);
        p.withPercentSize(1.0f, 1.0f);
        p.withLayer(-100);
        return p;
    }

    public static GuiPanorama of(ResourceLocation... faces) {
        GuiPanorama p = new GuiPanorama(0, 0, 0, 0, faces);
        p.withPercentSize(1.0f, 1.0f);
        p.withLayer(-100);
        return p;
    }

    public GuiPanorama withRotationSpeed(float degreesPerSecond) { this.rotationSpeed = degreesPerSecond; return this; }
    public GuiPanorama withPitch(float pitchDegrees) { this.pitch = pitchDegrees; return this; }
    public GuiPanorama withFov(float fovDegrees) { this.fov = fovDegrees; return this; }
    public GuiPanorama withYaw(float yawDegrees) { this.yaw = yawDegrees; return this; }
    public GuiPanorama withOverlayGradient(int topArgb, int bottomArgb) {
        this.overlayTopColor = topArgb;
        this.overlayBottomColor = bottomArgb;
        this.drawOverlay = (topArgb != 0 || bottomArgb != 0);
        return this;
    }

    public GuiPanorama withBottomShade(boolean enabled) {
        this.drawBottomShade = enabled;
        return this;
    }

    public GuiPanorama withBottomShade(int topArgb, int bottomArgb) {
        this.bottomShadeTopColor = topArgb;
        this.bottomShadeBottomColor = bottomArgb;
        this.drawBottomShade = (topArgb != 0 || bottomArgb != 0);
        return this;
    }

    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }
    public float getFov() { return fov; }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (deltaTime > 0.0f && rotationSpeed != 0.0f) {
            yaw = (yaw + rotationSpeed * deltaTime) % 360.0f;
        }
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (width <= 0 || height <= 0 || faces == null) return;
        int ax = getAbsoluteX();
        int ay = getAbsoluteY();
        gfx.drawCubemapPanorama(faces, ax, ay, width, height, yaw, pitch, fov);
        if (drawOverlay) {
            gfx.drawGradient(ax, ay, width, height, overlayTopColor, overlayBottomColor);
        }
        if (drawBottomShade) {
            gfx.drawGradient(ax, ay, width, height, bottomShadeTopColor, bottomShadeBottomColor);
        }
    }
}
