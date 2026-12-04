package com.x4yi.x4ui.client.gui.component.slider;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.common.State;

import java.util.function.Function;

public abstract class GuiSlider<T extends Number> extends GuiComponent {
    protected State<T> state;
    protected T min;
    protected T max;
    protected T step;
    protected boolean dragging = false;
    protected boolean horizontal = true;
    protected Function<T, String> labelFormatter = null;

    public GuiSlider(int x, int y, int width, int height, State<T> state, T min, T max, T step) {
        super(x, y, width, height);
        this.state = state;
        this.min = min;
        this.max = max;
        this.step = step;
        if (this.state != null) {
            this.bindState(this.state, val -> requestRender());
        }
    }

    protected abstract double getPercentage(T value);
    protected abstract T getValueFromPercentage(double percentage);

    public boolean isHorizontal() { return horizontal; }
    public void setHorizontal(boolean horizontal) { this.horizontal = horizontal; }
    public GuiSlider<T> withHorizontal(boolean horizontal) { setHorizontal(horizontal); return this; }
    public GuiSlider<T> withLabel(Function<T, String> formatter) { this.labelFormatter = formatter; return this; }

    @Override public GuiSlider<T> withPercentWidth(float percentWidth) { super.withPercentWidth(percentWidth); return this; }
    @Override public GuiSlider<T> withSize(int width, int height) { super.withSize(width, height); return this; }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        T value = state != null ? state.get() : min;
        double perc = Math.max(0.0, Math.min(1.0, getPercentage(value)));
        boolean hovered = isMouseOver(mouseX, mouseY) && enabled;
        String label = labelFormatter != null ? labelFormatter.apply(value) : null;
        getTheme().drawSlider(gfx, getAbsoluteX(), getAbsoluteY(), width, height, perc, horizontal, enabled, hovered, dragging, label);
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, int mouseButton) {
        if (!visible || !enabled) return false;
        if (!super.onMouseClick(mouseX, mouseY, mouseButton)) {
            if (isMouseOver(mouseX, mouseY) && mouseButton == 0) {
                dragging = true;
                captureDrag();
                updateValueFromMouse(mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onMouseRelease(int mouseX, int mouseY, int stateId) {
        if (dragging && stateId == 0) {
            dragging = false;
            releaseDrag();
            return true;
        }
        return super.onMouseRelease(mouseX, mouseY, stateId);
    }

    @Override
    public boolean onMouseDrag(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (!visible || !enabled) return false;
        if (dragging && clickedMouseButton == 0) {
            updateValueFromMouse(mouseX, mouseY);
            return true;
        }
        return super.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    protected void updateValueFromMouse(int mouseX, int mouseY) {
        if (state == null) return;
        double perc;
        if (horizontal) {
            int absX = getAbsoluteX();
            perc = (width > 0) ? (double) (mouseX - absX) / (double) width : 0.0;
        } else {
            int absY = getAbsoluteY();
            perc = (height > 0) ? (double) (absY + height - mouseY) / (double) height : 0.0;
        }
        perc = Math.max(0.0, Math.min(1.0, perc));
        state.set(getValueFromPercentage(perc));
    }
}
