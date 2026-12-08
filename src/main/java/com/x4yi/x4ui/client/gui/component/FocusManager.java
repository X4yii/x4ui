package com.x4yi.x4ui.client.gui.component;

import com.x4yi.x4ui.api.client.gui.IGraphics;
import com.x4yi.x4ui.client.gui.input.UIInput;

import java.util.ArrayList;
import java.util.List;

public final class FocusManager {
    public static final float DEFAULT_SCROLL_FOCUS_TIMEOUT = 0.25f;

    public interface PortalPopup {
        boolean isPortalOpen();
        boolean containsPortal(int mouseX, int mouseY);
        void renderPortal(IGraphics gfx, int mouseX, int mouseY, float partialTicks);
        boolean onPortalClick(int mouseX, int mouseY, int mouseButton);
        boolean onPortalScroll(int mouseX, int mouseY, int wheel);
    }

    GuiComponent focusedComponent = null;
    GuiComponent scrollFocusedComponent = null;
    float scrollFocusTimer = 0.0f;
    GuiComponent capturedDragComponent = null;
    final List<PortalPopup> portals = new ArrayList<>();

    void requestFocus(GuiComponent component) {
        if (focusedComponent != component) {
            if (focusedComponent != null) {
                focusedComponent.onFocusLost();
            }
            focusedComponent = component;
            UIInput.setRepeatEventsEnabled(focusedComponent != null && focusedComponent.wantsKeyRepeat());
            if (component != null) {
                component.onFocusGained();
            }
        }
    }

    void clearFocus(GuiComponent component) {
        if (focusedComponent == component && component != null) {
            focusedComponent = null;
            UIInput.setRepeatEventsEnabled(false);
            component.onFocusLost();
        }
    }

    public void clearAllFocus() {
        if (focusedComponent != null) {
            GuiComponent prev = focusedComponent;
            focusedComponent = null;
            UIInput.setRepeatEventsEnabled(false);
            prev.onFocusLost();
        }
        capturedDragComponent = null;
    }

    void requestScrollFocus(GuiComponent component) {
        scrollFocusedComponent = component;
        scrollFocusTimer = DEFAULT_SCROLL_FOCUS_TIMEOUT;
    }

    void clearScrollFocus() {
        scrollFocusedComponent = null;
        scrollFocusTimer = 0.0f;
    }

    void captureDrag(GuiComponent component) {
        capturedDragComponent = component;
    }

    void releaseDrag(GuiComponent component) {
        if (capturedDragComponent == component) {
            capturedDragComponent = null;
        }
    }

    public void registerPortal(PortalPopup popup) {
        if (popup != null && !portals.contains(popup)) {
            portals.add(popup);
        }
    }

    public void unregisterPortal(PortalPopup popup) {
        portals.remove(popup);
    }

    void tick(float deltaTime) {
        if (scrollFocusedComponent != null) {
            scrollFocusTimer -= deltaTime;
            if (scrollFocusTimer <= 0.0f) {
                scrollFocusedComponent = null;
                scrollFocusTimer = 0.0f;
            }
        }
    }

    void clearDangling(GuiComponent removed) {
        if (focusedComponent == removed || isDescendant(removed, focusedComponent)) {
            GuiComponent prev = focusedComponent;
            focusedComponent = null;
            UIInput.setRepeatEventsEnabled(false);
            if (prev != null) prev.onFocusLost();
        }
        if (scrollFocusedComponent == removed || isDescendant(removed, scrollFocusedComponent)) {
            scrollFocusedComponent = null;
            scrollFocusTimer = 0.0f;
        }
        if (capturedDragComponent == removed || isDescendant(removed, capturedDragComponent)) {
            capturedDragComponent = null;
        }
        if (removed instanceof PortalPopup) {
            portals.remove(removed);
        }
    }

    void renderPortals(IGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        if (portals.isEmpty()) return;
        List<PortalPopup> snapshot = new ArrayList<>(portals);
        for (int i = 0; i < snapshot.size(); i++) {
            PortalPopup p = snapshot.get(i);
            if (p.isPortalOpen()) {
                p.renderPortal(gfx, mouseX, mouseY, partialTicks);
            }
        }
    }

    boolean dispatchPortalClick(int mouseX, int mouseY, int mouseButton) {
        if (portals.isEmpty()) return false;
        List<PortalPopup> snapshot = new ArrayList<>(portals);
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            PortalPopup p = snapshot.get(i);
            if (p.isPortalOpen() && p.containsPortal(mouseX, mouseY)) {
                if (p.onPortalClick(mouseX, mouseY, mouseButton)) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean dispatchPortalScroll(int mouseX, int mouseY, int wheel) {
        if (portals.isEmpty()) return false;
        List<PortalPopup> snapshot = new ArrayList<>(portals);
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            PortalPopup p = snapshot.get(i);
            if (p.isPortalOpen() && p.containsPortal(mouseX, mouseY)) {
                if (p.onPortalScroll(mouseX, mouseY, wheel)) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean isPointInAnyPortal(int mouseX, int mouseY) {
        for (int i = portals.size() - 1; i >= 0; i--) {
            PortalPopup p = portals.get(i);
            if (p.isPortalOpen() && p.containsPortal(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDescendant(GuiComponent ancestor, GuiComponent candidate) {
        GuiComponent cur = candidate;
        while (cur != null) {
            if (cur == ancestor) return true;
            cur = cur.parent;
        }
        return false;
    }
}
