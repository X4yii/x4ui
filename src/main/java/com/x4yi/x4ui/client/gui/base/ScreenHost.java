package com.x4yi.x4ui.client.gui.base;

import com.x4yi.x4ui.client.gui.bus.UIStateBus;
import com.x4yi.x4ui.client.gui.component.GuiComponent;
import com.x4yi.x4ui.client.gui.component.GuiPanel;
import com.x4yi.x4ui.client.gui.component.layout.FlexAlign;
import com.x4yi.x4ui.client.gui.component.layout.FlexDirection;
import com.x4yi.x4ui.client.gui.input.UIInput;
import com.x4yi.x4ui.client.gui.utils.Insets;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import com.x4yi.x4ui.common.State;
import com.x4yi.x4ui.common.network.RpcResult;
import com.x4yi.x4ui.common.network.UINetwork;
import com.x4yi.x4ui.impl.client.gui.GLGraphics;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class ScreenHost {
    private static final AtomicLong NEXT_SCREEN_ID = new AtomicLong(1L);
    private final long screenOwnerId = NEXT_SCREEN_ID.getAndIncrement();
    public GuiPanel rootPanel;
    public GuiPanel managedWindow;
    public int managedMaxWidth = 0;
    public int managedMaxHeight = 0;

    public String boundChannelId;
    public final List<Long> pendingRpcIds = new ArrayList<>();

    private long lastRenderNanos = 0L;
    private float deltaTime = UIConstants.DEFAULT_DELTA_TIME;
    private boolean animateOpen = false;
    private float animationProgress = 1.0f;

    private String lastTooltipText = null;
    private List<String> cachedTooltipLines = Collections.emptyList();

    public void setAnimateOpen(boolean animateOpen) {
        this.animateOpen = animateOpen;
        this.animationProgress = animateOpen ? 0.0f : 1.0f;
    }

    public boolean isAnimateOpen() { return animateOpen; }
    public float getAnimationProgress() { return animationProgress; }
    public void bindChannel(String channelId) { this.boundChannelId = channelId; }

    public void sendActionToServer(String actionId, @Nullable NBTTagCompound data) {
        UINetwork.sendActionToServer(actionId, data);
    }

    public void sendActionOrLocal(String actionId, @Nullable NBTTagCompound data, @Nullable Runnable localFallback) {
        UINetwork.sendActionOrLocal(actionId, data, localFallback);
    }

    public <T> State<T> syncedState(String key, T initialValue) {
        return UIStateBus.getOrCreateForScreen(key, initialValue, screenOwnerId);
    }

    public long request(String rpcId, @Nullable NBTTagCompound params, Consumer<RpcResult> callback) {
        final long[] reqId = { -1L };
        final boolean[] completed = { false };
        long id = UINetwork.request(rpcId, params, res -> {
            completed[0] = true;
            if (reqId[0] > 0L) {
                pendingRpcIds.remove(Long.valueOf(reqId[0]));
            }
            if (callback != null) {
                callback.accept(res);
            }
        });
        reqId[0] = id;
        if (id > 0L && !completed[0]) {
            pendingRpcIds.add(id);
        }
        return id;
    }

    public GuiPanel createCenteredWindow(int maxWidth, int maxHeight, int screenW, int screenH) {
        if (rootPanel == null) return null;
        rootPanel.setFlexDirection(FlexDirection.VERTICAL);
        rootPanel.setAlignItems(FlexAlign.CENTER);
        rootPanel.setJustifyContent(FlexAlign.CENTER);
        rootPanel.setPadding(new Insets(UIConstants.WINDOW_ROOT_PADDING));

        this.managedMaxWidth = maxWidth;
        this.managedMaxHeight = maxHeight;
        int targetW = Math.min(maxWidth, Math.max(UIConstants.WINDOW_MIN_WIDTH, screenW - UIConstants.WINDOW_MARGIN));
        int targetH = maxHeight > 0 ? Math.min(maxHeight, Math.max(UIConstants.WINDOW_MIN_HEIGHT, screenH - UIConstants.WINDOW_MARGIN)) : 0;

        GuiPanel window = GuiPanel.card(UIConstants.WINDOW_CARD_PADDING, UIConstants.WINDOW_CARD_GAP);
        window.withPercentWidth(-1.0f);
        window.setWidth(targetW);
        if (maxHeight > 0) {
            window.setHugContent(false);
            window.setHeight(targetH);
        }
        this.managedWindow = window;
        rootPanel.addChild(window);
        return window;
    }

    public void resizeManagedWindow(int screenW, int screenH) {
        if (managedWindow != null && managedMaxWidth > 0) {
            managedWindow.setWidth(Math.min(managedMaxWidth, Math.max(UIConstants.WINDOW_MIN_WIDTH, screenW - UIConstants.WINDOW_MARGIN)));
            if (managedMaxHeight > 0) {
                managedWindow.setHeight(Math.min(managedMaxHeight, Math.max(UIConstants.WINDOW_MIN_HEIGHT, screenH - UIConstants.WINDOW_MARGIN)));
            }
        }
    }

    public float beginFrame() {
        UINetwork.sweepExpiredRpcs();
        long currentNanos = System.nanoTime();
        if (lastRenderNanos != 0L) {
            deltaTime = (currentNanos - lastRenderNanos) / 1_000_000_000.0f;
            if (deltaTime > UIConstants.MAX_DELTA_TIME) deltaTime = UIConstants.MAX_DELTA_TIME;
            if (deltaTime < 0.0f) deltaTime = 0.0f;
        }
        lastRenderNanos = currentNanos;
        GuiBaseScreen.deltaTime = deltaTime;

        if (animateOpen && animationProgress < 1.0f) {
            animationProgress = Math.min(1.0f, animationProgress + deltaTime * UIConstants.OPEN_ANIMATION_SPEED);
        }
        return deltaTime;
    }

    public void renderTooltip(int mouseX, int mouseY, int screenW, int screenH) {
        if (rootPanel == null) return;
        GLGraphics gfx = GLGraphics.INSTANCE;
        GuiComponent tooltipSource = rootPanel.getTooltipSource(mouseX, mouseY);
        if (tooltipSource == null) return;

        if (tooltipSource.getTooltipComponent() != null) {
            rootPanel.getTheme().drawTooltipComponent(gfx, tooltipSource.getTooltipComponent(), mouseX, mouseY, screenW, screenH);
        } else if (tooltipSource.getTooltipText() != null) {
            String text = tooltipSource.getTooltipText();
            if (!text.equals(lastTooltipText)) {
                lastTooltipText = text;
                cachedTooltipLines = (text.indexOf('\n') == -1)
                        ? Collections.singletonList(text)
                        : Arrays.asList(text.split("\n"));
            }
            rootPanel.getTheme().drawTooltip(gfx, cachedTooltipLines, mouseX, mouseY, screenW, screenH);
        }
    }

    public void cleanupOnClose() {
        List<Long> toCancel = new ArrayList<>(pendingRpcIds);
        pendingRpcIds.clear();
        for (Long id : toCancel) {
            UINetwork.cancelPendingRpc(id);
        }
        if (boundChannelId != null && !boundChannelId.isEmpty()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(UINetwork.INTERNAL_CHANNEL_KEY, boundChannelId);
            UINetwork.sendActionToServer(UINetwork.ACTION_UNSUBSCRIBE_CHANNEL, tag);
            boundChannelId = null;
        }
        UIStateBus.clearScreenStates(screenOwnerId);
        if (rootPanel != null) {
            rootPanel.destroy();
        }
        UIInput.setRepeatEventsEnabled(false);
        GLGraphics.INSTANCE.clearClip();
        managedWindow = null;
        managedMaxWidth = 0;
        managedMaxHeight = 0;
        lastRenderNanos = 0L;
        lastTooltipText = null;
        cachedTooltipLines = Collections.emptyList();
    }
}
