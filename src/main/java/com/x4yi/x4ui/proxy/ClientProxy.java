package com.x4yi.x4ui.proxy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.api.client.media.MediaRegistry;
import com.x4yi.x4ui.client.gui.ScreenRegistry;
import com.x4yi.x4ui.client.gui.animation.GuiAnimator;
import com.x4yi.x4ui.client.gui.base.GuiBaseContainer;
import com.x4yi.x4ui.client.gui.base.GuiBaseScreen;
import com.x4yi.x4ui.client.gui.bus.UIStateBus;
import com.x4yi.x4ui.client.gui.component.GuiLabel;
import com.x4yi.x4ui.client.gui.component.layout.FlexDirection;
import com.x4yi.x4ui.client.gui.component.toast.GuiToast;
import com.x4yi.x4ui.client.gui.component.toast.GuiToastManager;
import com.x4yi.x4ui.client.gui.overlay.GuiOverlayManager;
import com.x4yi.x4ui.client.gui.utils.Insets;
import com.x4yi.x4ui.client.gui.utils.ThemeRegistry;
import com.x4yi.x4ui.client.gui.utils.UIConstants;
import com.x4yi.x4ui.common.network.NetworkConfig;
import com.x4yi.x4ui.common.network.PacketServerCommand;
import com.x4yi.x4ui.common.network.RpcResult;
import com.x4yi.x4ui.common.network.UINetwork;
import com.x4yi.x4ui.impl.client.font.FontRegistry;
import com.x4yi.x4ui.impl.client.media.MediaManager;
import com.x4yi.x4ui.impl.client.media.MediaPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.ProgressManager;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    private int rpcSweepCounter = 0;

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MediaManager.setBinDir(event.getModConfigurationDirectory().getParentFile());
        MediaRegistry.setMediaEngineActivator(MediaManager::requireMediaEngine);
        scanModMediaManifests();
        MediaPipeline.getInstance().enqueuePreloads(MediaRegistry.getAllRegisteredMedia());
    }

    private void scanModMediaManifests() {
        try {
            for (ModContainer mod : Loader.instance().getActiveModList()) {
                String modId = mod.getModId().toLowerCase(Locale.ROOT);
                String path = "assets/" + modId + "/x4ui/media.json";
                InputStream is = getClass().getClassLoader().getResourceAsStream(path);
                if (is != null) {
                    try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                        JsonElement elem = new JsonParser().parse(reader);
                        if (elem.isJsonArray()) {
                            List<String> list = new ArrayList<>();
                            for (JsonElement item : elem.getAsJsonArray()) {
                                if (item.isJsonPrimitive()) list.add(item.getAsString());
                            }
                            MediaRegistry.registerMedia(modId, list);
                        } else if (elem.isJsonObject()) {
                            JsonObject obj = elem.getAsJsonObject();
                            if (obj.has("requireFFmpeg") && obj.get("requireFFmpeg").getAsBoolean()) {
                                MediaRegistry.requireFFmpeg(modId);
                            }
                            if (obj.has("videos") && obj.get("videos").isJsonArray()) {
                                List<String> list = new ArrayList<>();
                                for (JsonElement item : obj.getAsJsonArray("videos")) {
                                    if (item.isJsonPrimitive()) list.add(item.getAsString());
                                }
                                MediaRegistry.registerMedia(modId, list);
                            }
                        }
                    } catch (Throwable t) {
                        if (X4UIMeta.getLogger() != null) {
                            X4UIMeta.getLogger().warn("[X4UI Media] Failed to parse manifest for {}: {}", modId, t.getMessage());
                        }
                    }
                }
            }
        } catch (Throwable t) {
            if (X4UIMeta.getLogger() != null) {
                X4UIMeta.getLogger().warn("[X4UI Media] Failed to scan media manifests", t);
            }
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(GuiOverlayManager.INSTANCE);
        MinecraftForge.EVENT_BUS.register(GuiToastManager.INSTANCE);
        GuiOverlayManager.INSTANCE.registerOverlay(GuiToastManager.INSTANCE);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.getResourceManager() instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) mc.getResourceManager()).registerReloadListener(FontRegistry.INSTANCE);
        }
    }

    @Override
    public void loadComplete(FMLLoadCompleteEvent event) {
        super.loadComplete(event);
        List<MediaPipeline.PreloadTask> tasks = MediaPipeline.getInstance().getPendingPreloadTasks();
        boolean ffmpegRequired = MediaRegistry.isFFmpegRequired() || !tasks.isEmpty();
        int totalSteps = (ffmpegRequired ? 1 : 0) + tasks.size();
        if (totalSteps > 0) {
            ProgressManager.ProgressBar bar = ProgressManager.push("X4UI Media Engine", totalSteps);
            long startTime = System.nanoTime();
            long maxWaitNanos = UIConstants.PRELOAD_WAIT_TIMEOUT_MS * 1_000_000L;
            if (ffmpegRequired) {
                bar.step("X4UI: FFmpeg Media Engine");
                while (!MediaManager.isDownloadFinished() && (System.nanoTime() - startTime < maxWaitNanos)) {
                    try {
                        Thread.sleep(UIConstants.PRELOAD_POLL_INTERVAL_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            for (int i = 0; i < tasks.size(); i++) {
                MediaPipeline.PreloadTask task = tasks.get(i);
                bar.step("X4UI: [" + task.modId + "] " + task.fileName + " (" + (i + 1) + "/" + tasks.size() + ")");
                while (!task.finished && !task.failed && (System.nanoTime() - startTime < maxWaitNanos)) {
                    try {
                        Thread.sleep(UIConstants.PRELOAD_STALL_INTERVAL_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            ProgressManager.pop(bar);
            MediaPipeline.getInstance().clearPendingPreloadTasks();
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            GuiAnimator.update();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            if (++rpcSweepCounter >= NetworkConfig.RPC_SWEEP_INTERVAL_TICKS) {
                rpcSweepCounter = 0;
                UINetwork.sweepExpiredRpcs();
            }
        }
    }

    @Override
    public void handleClientHandshake(String serverVersion) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.addScheduledTask(() -> UINetwork.onClientHandshakeAccepted(serverVersion));
        } else {
            UINetwork.onClientHandshakeAccepted(serverVersion);
        }
    }

    @Override
    public void handleClientRpcResponse(long requestId, RpcResult result) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.addScheduledTask(() -> UINetwork.deliverRpcResult(requestId, result));
        } else {
            UINetwork.deliverRpcResult(requestId, result);
        }
    }

    @Override
    public void handleClientStateSync(String key, Object value) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.addScheduledTask(() -> UIStateBus.updateSyncedState(key, value));
        }
    }

    @Override
    public void handleClientStateBatch(Map<String, Object> entries) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            mc.addScheduledTask(() -> {
                for (Map.Entry<String, Object> e : entries.entrySet()) {
                    UIStateBus.updateSyncedState(e.getKey(), e.getValue());
                }
            });
        }
    }

    @Override
    public void handleClientCommand(byte command, String targetId, NBTTagCompound payload) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return;
        mc.addScheduledTask(() -> {
            if (command == PacketServerCommand.CMD_OPEN_SCREEN) {
                NBTTagCompound tag = payload != null ? payload : new NBTTagCompound();
                GuiScreen screen = ScreenRegistry.create(targetId, tag);
                if (screen != null) {
                    if (tag.hasKey(UINetwork.INTERNAL_CHANNEL_KEY)) {
                        String ch = tag.getString(UINetwork.INTERNAL_CHANNEL_KEY);
                        if (screen instanceof GuiBaseScreen) {
                            ((GuiBaseScreen) screen).bindChannel(ch);
                        } else if (screen instanceof GuiBaseContainer) {
                            ((GuiBaseContainer) screen).bindChannel(ch);
                        }
                    }
                    mc.displayGuiScreen(screen);
                }
            } else if (command == PacketServerCommand.CMD_CLOSE_SCREEN) {
                mc.displayGuiScreen(null);
            } else if (command == PacketServerCommand.CMD_SHOW_TOAST) {
                NBTTagCompound tag = payload != null ? payload : new NBTTagCompound();
                String title = tag.getString("title");
                String message = tag.getString("message");
                float rawDuration = tag.hasKey("duration") ? tag.getFloat("duration") : UIConstants.DEFAULT_TOAST_DURATION;
                float duration = Float.isFinite(rawDuration)
                        ? Math.max(UIConstants.MIN_TOAST_DURATION, Math.min(UIConstants.MAX_TOAST_DURATION, rawDuration))
                        : UIConstants.DEFAULT_TOAST_DURATION;
                GuiToast toast = new GuiToast(UIConstants.DEFAULT_TOAST_WIDTH, UIConstants.DEFAULT_TOAST_HEIGHT).withDuration(duration);
                toast.setPadding(new Insets(UIConstants.TOAST_PADDING));
                toast.setFlexDirection(FlexDirection.VERTICAL);
                toast.setGap(UIConstants.TOAST_GAP);
                int textColor = ThemeRegistry.getCurrentTheme().getTextColor();
                int subColor = ThemeRegistry.getCurrentTheme().getDisabledTextColor();
                if (!title.isEmpty()) {
                    toast.addChild(new GuiLabel(0, 0, title, textColor));
                }
                if (!message.isEmpty()) {
                    toast.addChild(new GuiLabel(0, 0, message, subColor));
                }
                GuiToastManager.INSTANCE.showToast(toast);
            }
        });
    }

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Runnable cleanup = () -> {
            UINetwork.onClientDisconnected();
            UIStateBus.clearScreenStates();
            UIStateBus.clearSessionStates();
            GuiAnimator.clearAnimations();
        };
        if (mc != null) {
            mc.addScheduledTask(cleanup);
        } else {
            cleanup.run();
        }
    }
}
