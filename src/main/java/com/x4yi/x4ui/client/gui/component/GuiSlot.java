package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.base.GuiBaseContainer;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import net.minecraft.inventory.Slot;

public class GuiSlot extends GuiComponent {
    private final Slot slot;
    private final GuiBaseContainer containerScreen;
    private final int originalSlotX;
    private final int originalSlotY;
    private final boolean hasOriginalCoords;

    public GuiSlot(Slot slot, GuiBaseContainer containerScreen) {
        super(0, 0, UIConstants.DEFAULT_SLOT_SIZE, UIConstants.DEFAULT_SLOT_SIZE);
        this.slot = slot;
        this.containerScreen = containerScreen;
        if (slot != null && slot.xPos != UIConstants.HIDDEN_SLOT_COORD && slot.yPos != UIConstants.HIDDEN_SLOT_COORD) {
            this.originalSlotX = slot.xPos;
            this.originalSlotY = slot.yPos;
            this.hasOriginalCoords = true;
        } else {
            this.originalSlotX = 0;
            this.originalSlotY = 0;
            this.hasOriginalCoords = false;
        }
    }

    public static GuiSlot of(Slot slot, GuiBaseContainer containerScreen) {
        return new GuiSlot(slot, containerScreen);
    }

    public static GuiSlot atContainerPosition(Slot slot, GuiBaseContainer containerScreen) {
        GuiSlot guiSlot = new GuiSlot(slot, containerScreen);
        if (slot != null) {
            guiSlot.setX(slot.xPos - 1);
            guiSlot.setY(slot.yPos - 1);
        }
        return guiSlot;
    }

    public Slot getSlot() { return slot; }

    @Override
    protected void onAttached(GuiComponent parent) {
        super.onAttached(parent);
        syncSlotPosition();
    }

    @Override
    protected void onEffectiveVisibilityChanged(boolean effectivelyVisible) {
        super.onEffectiveVisibilityChanged(effectivelyVisible);
        if (!effectivelyVisible && slot != null) {
            slot.xPos = UIConstants.HIDDEN_SLOT_COORD;
            slot.yPos = UIConstants.HIDDEN_SLOT_COORD;
        } else {
            syncSlotPosition();
        }
    }

    @Override
    protected void onDetached() {
        super.onDetached();
        if (slot != null) {
            slot.xPos = UIConstants.HIDDEN_SLOT_COORD;
            slot.yPos = UIConstants.HIDDEN_SLOT_COORD;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (slot != null && hasOriginalCoords) {
            slot.xPos = originalSlotX;
            slot.yPos = originalSlotY;
        }
    }

    @Override protected void onBoundsChanged() { syncSlotPosition(); }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        syncSlotPosition();
    }

    private void syncSlotPosition() {
        if (slot == null || containerScreen == null || this.parent == null) return;
        if (!isEffectivelyVisible() || isClippedByAncestors()) {
            slot.xPos = UIConstants.HIDDEN_SLOT_COORD;
            slot.yPos = UIConstants.HIDDEN_SLOT_COORD;
        } else {
            slot.xPos = getAbsoluteX() - containerScreen.getGuiLeft() + 1;
            slot.yPos = getAbsoluteY() - containerScreen.getGuiTop() + 1;
        }
    }

    private boolean isClippedByAncestors() {
        int absX = getAbsoluteX();
        int absY = getAbsoluteY();
        GuiComponent current = this.parent;
        while (current != null) {
            if (current instanceof GuiScrollPanel) {
                int pX = current.getAbsoluteX();
                int pY = current.getAbsoluteY();
                int pW = current.getWidth();
                int pH = current.getHeight();
                if (absX < pX || absX + width > pX + pW || absY < pY || absY + height > pY + pH) {
                    return true;
                }
            }
            current = current.getParent();
        }
        return false;
    }

    @Override
    protected void renderSelf(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        getTheme().drawSlot(gfx, getAbsoluteX(), getAbsoluteY(), width, height);
    }
}
