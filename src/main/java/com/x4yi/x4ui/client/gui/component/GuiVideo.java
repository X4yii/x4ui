package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.api.client.media.IVideoControlsLayout;
import com.x4yi.x4ui.api.client.media.IVideoDecoder;
import com.x4yi.x4ui.client.gui.component.video.DefaultVideoControlsLayout;
import com.x4yi.x4ui.client.gui.component.video.VideoPlaybackController;
import com.x4yi.x4ui.impl.client.media.MediaPlayer;

import java.util.function.Consumer;

public class GuiVideo extends GuiComponent {
    private final VideoPlaybackController controller = new VideoPlaybackController();
    private float videoAlpha = 1.0f;
    private float videoR = 1.0f;
    private float videoG = 1.0f;
    private float videoB = 1.0f;
    private IVideoControlsLayout controlsLayout;
    private boolean controlsEnabled = true;
    private String loadingStatus = null;
    private int loadingProgress = -1;
    private Consumer<String> onError = null;

    public GuiVideo(int x, int y, int width, int height) {
        super(x, y, width, height);
        controller.setCallbacks(this::setLoadingState, err -> {
            if (onError != null) onError.accept(err);
        });
        setControlsLayout(new DefaultVideoControlsLayout());
    }

    public static GuiVideo of(String url, int width, int height) {
        GuiVideo v = new GuiVideo(0, 0, width, height);
        v.setVideoUrl(url);
        return v;
    }

    public GuiVideo withOnError(Consumer<String> onError) {
        this.onError = onError;
        return this;
    }

    public GuiVideo setModId(String modId) {
        controller.setModId(modId);
        return this;
    }

    public String getVideoError() { return controller.getVideoError(); }

    public GuiVideo setVideoUrl(String url) {
        controller.setVideoUrl(url);
        return this;
    }

    public String getVideoUrl() { return controller.getVideoUrl(); }

    public GuiVideo setAlpha(float alpha) {
        this.videoAlpha = Math.max(0.0f, Math.min(1.0f, alpha));
        return this;
    }

    public GuiVideo setColor(float r, float g, float b) {
        this.videoR = Math.max(0.0f, Math.min(1.0f, r));
        this.videoG = Math.max(0.0f, Math.min(1.0f, g));
        this.videoB = Math.max(0.0f, Math.min(1.0f, b));
        return this;
    }

    public GuiVideo setVolume(float volume) {
        controller.setVolume(volume);
        return this;
    }

    public float getVolume() { return controller.getAudioVolume(); }

    public GuiVideo setMuted(boolean muted) {
        controller.setMuted(muted);
        return this;
    }

    public boolean isMuted() { return controller.isAudioMuted(); }

    public GuiVideo setAudioEnabled(boolean enabled) {
        controller.setAudioEnabled(enabled);
        return this;
    }

    public boolean isAudioEnabled() { return controller.isAudioEnabled(); }
    public boolean isPlaying() { return controller.isPlaying(); }

    public GuiVideo setControlsEnabled(boolean enabled) {
        this.controlsEnabled = enabled;
        return this;
    }

    public boolean isControlsEnabled() { return this.controlsEnabled; }

    public GuiVideo setControlsLayout(IVideoControlsLayout layout) {
        if (this.controlsLayout != null) {
            this.controlsLayout.detach();
        }
        this.controlsLayout = layout;
        if (this.controlsLayout != null) {
            this.controlsLayout.attach(this);
        }
        return this;
    }

    public IVideoControlsLayout getControlsLayout() { return this.controlsLayout; }

    public void setLoadingState(String status, int progressPercent) {
        this.loadingStatus = status;
        this.loadingProgress = progressPercent;
    }

    public void clearLoadingState() {
        this.loadingStatus = null;
        this.loadingProgress = -1;
    }

    public MediaPlayer getMediaPlayer() { return controller.getMediaPlayer(); }
    public void play() { controller.play(); }
    public void pause() { controller.pause(); }
    public void stop() { controller.reset(); }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (controlsEnabled && controlsLayout != null) {
            controlsLayout.update(deltaTime);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        controller.destroy();
        if (controlsLayout != null) {
            controlsLayout.detach();
            controlsLayout = null;
        }
    }

    @Override
    public void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        IVideoDecoder decoder = controller.getMediaPlayer().getVideoDecoder();
        String activeErr = (decoder != null && decoder.isError()) ? decoder.getErrorMessage() : controller.getVideoError();
        if (activeErr != null && !activeErr.isEmpty()) {
            gfx.drawRect(absX, absY, width, height, getTheme().getBackgroundColor());
            gfx.drawBorder(absX, absY, width, height, 1, getTheme().getCardBorderColor());
            gfx.drawSplitString(activeErr, absX + 8, absY + 8, Math.max(20, width - 16), getTheme().getButtonDangerColor(), false);
            return;
        }
        if (decoder == null && controller.getVideoUrl() == null) {
            gfx.drawRect(absX, absY, width, height, 0xFF000000);
            return;
        }
        controller.updateFrameTexture(gfx);
        int texId = controller.getGlTextureId();
        if (controller.hasUploadedFirstFrame() && texId != -1) {
            int a = (int) (videoAlpha * 255.0f) & 0xFF;
            int r = (int) (videoR * 255.0f) & 0xFF;
            int g = (int) (videoG * 255.0f) & 0xFF;
            int b = (int) (videoB * 255.0f) & 0xFF;
            gfx.pushColorTint((a << 24) | (r << 16) | (g << 8) | b);
            gfx.drawRawTexture(texId, absX, absY, width, height);
            gfx.popColorTint();
            if (controlsEnabled && controlsLayout != null) {
                controlsLayout.render(gfx, mouseX, mouseY, partialTicks);
            }
        } else {
            gfx.drawRect(absX, absY, width, height, 0xFF000000);
            int accent = getTheme().getPrimaryColor();
            if (loadingStatus != null) {
                String label = (loadingProgress >= 0) ? (loadingStatus + " (" + loadingProgress + "%)") : loadingStatus;
                gfx.drawString(label, absX + 10, absY + height / 2.0f - 8, accent, true);
                if (loadingProgress >= 0) {
                    int pBarW = Math.max(20, width - 24);
                    gfx.drawRoundedRect(absX + 10, absY + height / 2 + 6, pBarW, 4, 2, 0x55FFFFFF);
                    int filledW = (int) (pBarW * (Math.max(0, Math.min(100, loadingProgress)) / 100.0f));
                    if (filledW > 0) {
                        gfx.drawRoundedRect(absX + 10, absY + height / 2 + 6, filledW, 4, 2, accent);
                    }
                }
            } else if (controller.isPlaying()) {
                gfx.drawString("Loading...", absX + 10, absY + height / 2.0f - 4, 0xFFFFFFFF, true);
            }
        }
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (controlsEnabled && controlsLayout != null && controlsLayout.onMouseClick(mouseX, mouseY, mouseButton)) {
            return true;
        }
        if (mouseButton == 0 && isMouseOver(mouseX, mouseY)) {
            if (isPlaying()) {
                pause();
            } else {
                play();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean onMouseDrag(int mouseX, int mouseY, int mouseButton, long timeSinceLastClick) {
        if (!visible || !enabled) return false;
        if (controlsEnabled && controlsLayout != null && controlsLayout.onMouseDrag(mouseX, mouseY, mouseButton, timeSinceLastClick)) {
            return true;
        }
        return super.onMouseDrag(mouseX, mouseY, mouseButton, timeSinceLastClick);
    }

    @Override
    public boolean onMouseRelease(int mouseX, int mouseY, int state) {
        if (!visible || !enabled) return false;
        if (controlsEnabled && controlsLayout != null && controlsLayout.onMouseRelease(mouseX, mouseY, state)) {
            return true;
        }
        return super.onMouseRelease(mouseX, mouseY, state);
    }
}
