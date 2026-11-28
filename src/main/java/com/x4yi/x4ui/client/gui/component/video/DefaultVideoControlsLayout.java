package com.x4yi.x4ui.client.gui.component.video;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.api.client.media.IVideoControlsLayout;
import com.x4yi.x4ui.client.gui.component.GuiVideo;

import java.util.Locale;

public class DefaultVideoControlsLayout implements IVideoControlsLayout {
    private static final int BAR_PADDING = 8;
    private static final int GRADIENT_HEIGHT = 56;
    private static final int MUTE_HITBOX_WIDTH = 44;
    private static final float IDLE_HIDE_SECONDS = 2.5f;
    private static final float FADE_IN_SPEED = 6.0f;
    private static final float FADE_OUT_SPEED = 3.0f;

    private GuiVideo video;
    private float controlsAlpha = 0.0f;
    private float idleTimer = 0.0f;
    private boolean isScrubbing = false;
    private double scrubTargetTime = 0.0;
    private int lastMouseX = -1;
    private int lastMouseY = -1;

    @Override
    public void attach(GuiVideo video) {
        this.video = video;
        this.controlsAlpha = 1.0f;
        this.idleTimer = 0.0f;
    }

    @Override
    public void detach() {
        this.video = null;
        this.isScrubbing = false;
    }

    @Override
    public void update(float deltaTime) {
        if (video == null) return;
        if (video.isPlaying() && !isScrubbing) {
            idleTimer += deltaTime;
        } else {
            idleTimer = 0.0f;
        }
        float targetAlpha = (isScrubbing || !video.isPlaying() || idleTimer < IDLE_HIDE_SECONDS) ? 1.0f : 0.0f;
        if (controlsAlpha < targetAlpha) {
            controlsAlpha = Math.min(targetAlpha, controlsAlpha + deltaTime * FADE_IN_SPEED);
        } else if (controlsAlpha > targetAlpha) {
            controlsAlpha = Math.max(targetAlpha, controlsAlpha - deltaTime * FADE_OUT_SPEED);
        }
    }

    @Override
    public void render(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (video == null) return;
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            if (isInsideVideo(mouseX, mouseY)) {
                idleTimer = 0.0f;
            }
        }
        if (controlsAlpha <= 0.02f) return;
        int absX = video.getAbsoluteX();
        int absY = video.getAbsoluteY();
        int width = video.getWidth();
        int height = video.getHeight();
        gfx.pushAlpha(controlsAlpha);
        int gradH = Math.min(height, GRADIENT_HEIGHT);
        gfx.drawGradient(absX, absY + height - gradH, width, gradH, 0x00000000, 0xCC0B0E17);
        int barX = absX + BAR_PADDING;
        int barW = Math.max(20, width - BAR_PADDING * 2);
        int barBaseY = absY + height - 28;
        boolean barHovered = (mouseX >= barX && mouseX <= barX + barW && mouseY >= barBaseY - 4 && mouseY <= barBaseY + 8);
        int barHeight = (barHovered || isScrubbing) ? 5 : 3;
        int barY = barBaseY - (barHeight - 3) / 2;
        gfx.drawRoundedRect(barX, barY, barW, barHeight, 2, 0x55FFFFFF);
        double duration = video.getMediaPlayer().getDuration();
        double current = isScrubbing ? scrubTargetTime : video.getMediaPlayer().getPlaybackTimeSec();
        float progress = (duration > 0) ? (float) Math.max(0.0, Math.min(1.0, current / duration)) : 0.0f;
        int playedW = (int) (barW * progress);
        if (playedW > 0) {
            gfx.drawRoundedRect(barX, barY, playedW, barHeight, 2, 0xFF00E5FF);
        }
        int thumbX = barX + playedW;
        int thumbY = barY + barHeight / 2;
        int thumbRadius = (barHovered || isScrubbing) ? 5 : 3;
        gfx.drawCircle(thumbX, thumbY, thumbRadius, 0xFF00E5FF);
        if (barHovered && duration > 0) {
            float hoverRatio = Math.max(0.0f, Math.min(1.0f, (float) (mouseX - barX) / barW));
            double hoverSec = hoverRatio * duration;
            String hoverStr = String.format(Locale.ROOT, "%02d:%02d", (int) (hoverSec / 60), (int) (hoverSec % 60));
            int ttW = 32;
            int ttH = 12;
            int ttX = Math.max(absX, Math.min(absX + width - ttW, mouseX - ttW / 2));
            int ttY = barY - 16;
            gfx.drawRoundedRect(ttX, ttY, ttW, ttH, 3, 0xEE121520);
            gfx.drawRoundedBorder(ttX, ttY, ttW, ttH, 3, 1, 0xFF2A3048);
            gfx.drawString(hoverStr, ttX + 3, ttY + 2, 0xFFFFFFFF, false);
        }
        int rowY = absY + height - 20;
        String playGlyph = video.isPlaying() ? "||" : ">";
        boolean playHovered = (mouseX >= absX + 6 && mouseX <= absX + 26 && mouseY >= rowY - 3 && mouseY <= rowY + 15);
        gfx.drawString(playGlyph, absX + 10, rowY, playHovered ? 0xFF00E5FF : 0xFFFFFFFF, false);
        int curM = (int) (Math.max(0, current) / 60);
        int curS = (int) (Math.max(0, current) % 60);
        int durM = (duration > 0) ? (int) (duration / 60) : 0;
        int durS = (duration > 0) ? (int) (duration % 60) : 0;
        String timeStr = String.format(Locale.ROOT, "%02d:%02d / %02d:%02d", curM, curS, durM, durS);
        gfx.drawString(timeStr, absX + 28, rowY + 1, 0xFFD0D0D0, false);
        int volBtnX = absX + width - MUTE_HITBOX_WIDTH - 4;
        boolean volHovered = (mouseX >= volBtnX && mouseX <= absX + width - 4 && mouseY >= rowY - 3 && mouseY <= rowY + 15);
        String volStr = video.isMuted() ? "[MUTE]" : String.format(Locale.ROOT, "[%d%%]", (int) (video.getVolume() * 100));
        int volColor = volHovered ? 0xFF00E5FF : (video.isMuted() ? 0xFFFF5555 : 0xFFB0C0E0);
        gfx.drawString(volStr, volBtnX, rowY + 1, volColor, false);
        gfx.popAlpha();
    }

    private boolean isInsideVideo(int mouseX, int mouseY) {
        if (video == null) return false;
        int absX = video.getAbsoluteX();
        int absY = video.getAbsoluteY();
        return mouseX >= absX && mouseX < absX + video.getWidth()
                && mouseY >= absY && mouseY < absY + video.getHeight();
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (video == null || controlsAlpha < 0.25f || mouseButton != 0) return false;
        int absX = video.getAbsoluteX();
        int absY = video.getAbsoluteY();
        int width = video.getWidth();
        int height = video.getHeight();
        int barX = absX + BAR_PADDING;
        int barW = Math.max(20, width - BAR_PADDING * 2);
        int barBaseY = absY + height - 28;
        if (mouseX >= barX && mouseX <= barX + barW && mouseY >= barBaseY - 6 && mouseY <= barBaseY + 10) {
            double duration = video.getMediaPlayer().getDuration();
            if (duration > 0) {
                isScrubbing = true;
                float ratio = Math.max(0.0f, Math.min(1.0f, (float) (mouseX - barX) / barW));
                scrubTargetTime = ratio * duration;
                idleTimer = 0.0f;
                return true;
            }
        }
        int rowY = absY + height - 20;
        if (mouseX >= absX + 6 && mouseX <= absX + 26 && mouseY >= rowY - 3 && mouseY <= rowY + 15) {
            if (video.isPlaying()) {
                video.pause();
            } else {
                video.play();
            }
            idleTimer = 0.0f;
            return true;
        }
        int volBtnX = absX + width - MUTE_HITBOX_WIDTH - 4;
        if (mouseX >= volBtnX && mouseX <= absX + width - 4 && mouseY >= rowY - 3 && mouseY <= rowY + 15) {
            video.setMuted(!video.isMuted());
            idleTimer = 0.0f;
            return true;
        }
        return false;
    }

    @Override
    public boolean onMouseDrag(int mouseX, int mouseY, int mouseButton, long timeSinceLastClick) {
        if (video == null || mouseButton != 0 || !isScrubbing) return false;
        int absX = video.getAbsoluteX();
        int barX = absX + BAR_PADDING;
        int barW = Math.max(20, video.getWidth() - BAR_PADDING * 2);
        double duration = video.getMediaPlayer().getDuration();
        if (duration > 0) {
            float ratio = Math.max(0.0f, Math.min(1.0f, (float) (mouseX - barX) / barW));
            scrubTargetTime = ratio * duration;
            idleTimer = 0.0f;
            return true;
        }
        return false;
    }

    @Override
    public boolean onMouseRelease(int mouseX, int mouseY, int state) {
        if (isScrubbing) {
            isScrubbing = false;
            idleTimer = 0.0f;
            if (video != null) {
                video.getMediaPlayer().seek(scrubTargetTime);
            }
            return true;
        }
        return false;
    }
}
