package com.x4yi.x4ui.client.gui.base;

import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiPanel;
import com.x4yi.x4ui.client.gui.component.layout.DockSide;
import com.x4yi.x4ui.client.gui.input.UIInput;
import com.x4yi.x4ui.client.gui.utils.ITheme;
import com.x4yi.x4ui.client.gui.utils.ScreenBackdrop;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import com.x4yi.x4ui.common.State;
import com.x4yi.x4ui.common.network.RpcResult;
import com.x4yi.x4ui.common.sync.NetworkSyncHelper;
import com.x4yi.x4ui.impl.client.gui.GLGraphics;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public abstract class GuiBaseContainer extends GuiContainer {
    protected final ScreenHost host = new ScreenHost();
    private final ContainerSidePanelLayout sidePanelLayout = new ContainerSidePanelLayout();
    protected final List<Rectangle> jeiRecipeAreas = new ArrayList<>();
    private final List<Rectangle> cachedJeiAreas = new ArrayList<>();
    private boolean jeiAreasDirty = true;
    private boolean rootConsumedMouse = false;
    protected GuiPanel rootPanel;
    protected boolean dimBackground = true;
    protected int dimColor = UIConstants.DEFAULT_DIM_COLOR;
    protected ScreenBackdrop backdrop = ScreenBackdrop.THEME_DEFAULT;
    protected ITheme pendingTheme = null;

    public GuiBaseContainer(Container inventorySlotsIn) {
        super(inventorySlotsIn);
        host.setAnimateOpen(false);
    }

    public GuiPanel getRootPanel() { return rootPanel; }
    public Container getContainer() { return this.inventorySlots; }
    public void bindChannel(String channelId) { host.bindChannel(channelId); }
    public void sendActionToServer(String actionId, @Nullable NBTTagCompound data) { host.sendActionToServer(actionId, data); }
    public void sendActionOrLocal(String actionId, @Nullable NBTTagCompound data, @Nullable Runnable localFallback) { host.sendActionOrLocal(actionId, data, localFallback); }
    public <T> State<T> syncedState(String key, T initialValue) { return host.syncedState(key, initialValue); }
    public long request(String rpcId, @Nullable NBTTagCompound params, Consumer<RpcResult> callback) { return host.request(rpcId, params, callback); }
    public void setAnimateOpen(boolean animateOpen) { host.setAnimateOpen(animateOpen); }
    public void setTheme(ITheme theme) {
        this.pendingTheme = theme;
        if (rootPanel != null) rootPanel.setTheme(theme);
    }
    public void setDimBackground(boolean dimBackground) { this.dimBackground = dimBackground; }
    public void setDimColor(int dimColor) { this.dimColor = dimColor; }
    public void setBackdrop(ScreenBackdrop backdrop) { this.backdrop = backdrop != null ? backdrop : ScreenBackdrop.THEME_DEFAULT; }
    public ScreenBackdrop getBackdrop() { return backdrop; }
    public int getGuiLeft() { return this.guiLeft; }
    public int getGuiTop() { return this.guiTop; }

    public GuiBaseContainer attachSidePanel(DockSide side, GuiComponent panel) {
        return attachSidePanel(side, panel, 0, 0);
    }

    public GuiBaseContainer attachSidePanel(DockSide side, GuiComponent panel, int offset, int gap) {
        sidePanelLayout.attach(side, panel, offset, gap, rootPanel);
        if (rootPanel != null) {
            layoutSidePanelsAndSync();
        }
        return this;
    }

    public void requestSidePanelLayout() {
        sidePanelLayout.markDirty();
    }

    public void layoutSidePanelsAndSync() {
        if (rootPanel == null) return;
        int[] rect = sidePanelLayout.layoutAndSync(rootPanel, host.managedWindow, Math.max(1, this.width), Math.max(1, this.height), this.xSize, this.ySize);
        this.guiLeft = rect[0];
        this.guiTop = rect[1];
        if (host.managedWindow != null) {
            this.xSize = rect[2];
            this.ySize = rect[3];
        }
        jeiAreasDirty = true;
    }

    @Override
    protected boolean hasClickedOutside(int mouseX, int mouseY, int guiLeftIn, int guiTopIn) {
        if (!super.hasClickedOutside(mouseX, mouseY, guiLeftIn, guiTopIn)) return false;
        return !sidePanelLayout.containsPoint(mouseX, mouseY);
    }

    protected GuiPanel createCenteredWindow(int maxWidth, int maxHeight) {
        return host.createCenteredWindow(maxWidth, maxHeight, this.width, this.height);
    }

    @Override
    public void initGui() {
        if (this.mc != null) {
            super.initGui();
            GuiBaseScreen.currentScaleFactor = new ScaledResolution(mc).getScaleFactor();
        }
        if (rootPanel == null) {
            rootPanel = new GuiPanel(0, 0, width, height);
            if (pendingTheme != null) rootPanel.setTheme(pendingTheme);
            host.rootPanel = rootPanel;
            jeiRecipeAreas.clear();
            jeiAreasDirty = true;
            sidePanelLayout.attachAllToRoot(rootPanel);
            initComponents();
            rootPanel.update(0.0f);
            if (!sidePanelLayout.isEmpty()) {
                layoutSidePanelsAndSync();
            }
        } else {
            rootPanel.setWidth(width);
            rootPanel.setHeight(height);
            host.resizeManagedWindow(this.width, this.height);
            sidePanelLayout.markDirty();
            rootPanel.requestLayout();
            rootPanel.update(0.0f);
            if (!sidePanelLayout.isEmpty()) {
                layoutSidePanelsAndSync();
            }
            onScreenResize(width, height);
        }
    }

    protected void onScreenResize(int newWidth, int newHeight) {}
    protected void onScreenTick() {}
    protected abstract void initComponents();

    @Override
    public void updateScreen() {
        super.updateScreen();
        onScreenTick();
    }

    @Override
    public void drawDefaultBackground() {}

    public void sendButtonClick(int buttonId) {
        if (this.mc != null && this.mc.playerController != null && this.inventorySlots != null) {
            this.mc.playerController.sendEnchantPacket(this.inventorySlots.windowId, buttonId);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float dt = host.beginFrame();
        if (rootPanel != null) {
            rootPanel.update(dt);
            if (!sidePanelLayout.isEmpty() && sidePanelLayout.hasChanged(this.width, this.height, host.managedWindow, this.xSize, this.ySize)) {
                layoutSidePanelsAndSync();
            }
        }
        GLGraphics gfx = GLGraphics.INSTANCE;
        gfx.reset();
        if (rootPanel != null) {
            ScreenBackdrop activeBackdrop = dimBackground ? backdrop : ScreenBackdrop.NONE;
            if (activeBackdrop != ScreenBackdrop.NONE) {
                rootPanel.getTheme().drawScreenBackground(gfx, this.width, this.height, activeBackdrop, dimColor);
            }
        }
        float anim = host.getAnimationProgress();
        boolean scaled = anim < 1.0f;
        if (scaled) {
            gfx.save();
            float scale = UIConstants.OPEN_ANIMATION_START_SCALE + (UIConstants.OPEN_ANIMATION_SCALE_DELTA * anim);
            gfx.scale(scale, scale, width / 2.0f, height / 2.0f);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (scaled) {
            gfx.restore();
        }
        this.renderHoveredToolTip(mouseX, mouseY);
        host.renderTooltip(mouseX, mouseY, this.width, this.height);
    }

    public List<Rectangle> getJeiRecipeAreas() {
        List<Rectangle> sideAreas = sidePanelLayout.getJeiAreas();
        if (sideAreas.isEmpty()) return jeiRecipeAreas;
        if (jeiAreasDirty) {
            cachedJeiAreas.clear();
            cachedJeiAreas.addAll(jeiRecipeAreas);
            cachedJeiAreas.addAll(sideAreas);
            jeiAreasDirty = false;
        }
        return Collections.unmodifiableList(cachedJeiAreas);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        if (rootPanel != null) {
            rootPanel.render(GLGraphics.INSTANCE, mouseX, mouseY, partialTicks);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        rootConsumedMouse = false;
        if (rootPanel != null && rootPanel.onMouseClick(mouseX, mouseY, mouseButton)) {
            rootConsumedMouse = true;
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        boolean handled = rootPanel != null && rootPanel.onMouseRelease(mouseX, mouseY, state);
        boolean wasConsumed = rootConsumedMouse;
        rootConsumedMouse = false;
        if (handled || wasConsumed) return;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (rootPanel != null && rootPanel.onMouseDrag(mouseX, mouseY, clickedMouseButton, timeSinceLastClick)) {
            return;
        }
        if (rootConsumedMouse) return;
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (rootPanel != null && rootPanel.onKeyPress(typedChar, keyCode)) return;
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = UIInput.getEventDWheel();
        if (rootPanel != null) {
            if (wheel != 0) {
                int mouseX = UIInput.safeMouseX(this.mc, this.width);
                int mouseY = UIInput.safeMouseY(this.mc, this.height);
                if (rootPanel.onMouseScroll(mouseX, mouseY, wheel)) return;
            }
            rootPanel.handleMouseInput();
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        host.cleanupOnClose();
        sidePanelLayout.clear();
        jeiRecipeAreas.clear();
        cachedJeiAreas.clear();
        jeiAreasDirty = true;
        rootConsumedMouse = false;
        this.rootPanel = null;
        this.host.rootPanel = null;
        NetworkSyncHelper.unbindContainer(this.inventorySlots);
    }

    protected void addComponent(GuiComponent component) { if (rootPanel != null) rootPanel.addChild(component); }
    protected void removeComponent(GuiComponent component) { if (rootPanel != null) rootPanel.removeChild(component); }
}
