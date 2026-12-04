package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import com.x4yi.x4ui.common.State;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.init.SoundEvents;

import java.util.function.Consumer;

public class GuiToggle extends GuiComponent {
    protected boolean state;
    protected State<Boolean> boundState;
    private Runnable stateUnbinder = null;
    protected Consumer<Boolean> onStateChanged;
    protected String label;
    protected float animationLerp = 0.0f;

    public GuiToggle(int x, int y, int width, int height, String label, boolean defaultState, Consumer<Boolean> onStateChanged) {
        super(x, y, width, height);
        this.label = label;
        this.state = defaultState;
        this.onStateChanged = onStateChanged;
        this.animationLerp = state ? 1.0f : 0.0f;
    }

    public GuiToggle(int x, int y, int width, int height, String label, State<Boolean> state) {
        this(x, y, width, height, label, state != null && Boolean.TRUE.equals(state.get()), null);
        if (state != null) bindState(state);
    }

    public static GuiToggle of(String label, State<Boolean> state) {
        return new GuiToggle(0, 0, 140, UIConstants.DEFAULT_BUTTON_HEIGHT, label, state).withPercentWidth(1.0f);
    }

    public GuiToggle bindState(State<Boolean> state) {
        if (stateUnbinder != null) {
            stateUnbinder.run();
            stateUnbinder = null;
        }
        this.boundState = state;
        this.state = state != null && Boolean.TRUE.equals(state.get());
        this.animationLerp = this.state ? 1.0f : 0.0f;
        if (state != null) {
            Consumer<Boolean> listener = val -> {
                if (isDestroyed()) return;
                net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getMinecraft();
                Runnable apply = () -> {
                    if (!isDestroyed()) {
                        this.state = Boolean.TRUE.equals(val);
                    }
                };
                if (client == null || client.isCallingFromMinecraftThread()) {
                    apply.run();
                } else {
                    client.addScheduledTask(apply);
                }
            };
            Runnable unbind = state.addListenerWithUnbinder(listener);
            stateUnbinder = unbind;
            addUnbinder(() -> {
                if (stateUnbinder == unbind) {
                    unbind.run();
                    stateUnbinder = null;
                }
            });
        }
        return this;
    }

    @Override public GuiToggle withPercentWidth(float percentWidth) { super.withPercentWidth(percentWidth); return this; }
    @Override public GuiToggle withSize(int width, int height) { super.withSize(width, height); return this; }

    public boolean getState() { return state; }

    public void setState(boolean state) {
        if (this.state != state) {
            this.state = state;
            if (boundState != null) boundState.set(state);
            if (onStateChanged != null) onStateChanged.accept(state);
        }
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        float target = state ? 1.0f : 0.0f;
        float speed = Math.min(1.0f, 15.0f * deltaTime);
        animationLerp += (target - animationLerp) * speed;
        if (Math.abs(target - animationLerp) < 0.01f) animationLerp = target;
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        boolean hovered = isMouseOver(mouseX, mouseY) && enabled;
        getTheme().drawToggle(gfx, getAbsoluteX(), getAbsoluteY(), width, height, label, state, animationLerp, enabled, hovered);
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (!super.onMouseClick(mouseX, mouseY, mouseButton)) {
            if (isMouseOver(mouseX, mouseY) && mouseButton == 0) {
                if (mc != null && mc.getSoundHandler() != null) {
                    mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
                setState(!state);
                return true;
            }
        }
        return false;
    }
}
