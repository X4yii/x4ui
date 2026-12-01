package com.x4yi.x4ui;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.SidedProxy;
import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.common.network.UINetwork;
import com.x4yi.x4ui.proxy.CommonProxy;
import org.apache.logging.log4j.Logger;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.relauncher.Side;
import java.util.Map;
@Mod(modid = X4UI.MODID, name = X4UI.NAME, version = X4UI.VERSION)
public class X4UI {
    public static final String MODID = X4UIMeta.MODID;
    public static final String NAME = X4UIMeta.NAME;
    public static final String VERSION = X4UIMeta.VERSION;
    @NetworkCheckHandler
    public boolean checkRemoteVersions(Map<String, String> remoteVersions, Side side) {
        if (side == Side.SERVER) {
            return true;
        }
        String remoteVer = remoteVersions.get(MODID);
        return VERSION.equals(remoteVer);
    }
    @SidedProxy(clientSide = "com.x4yi.x4ui.proxy.ClientProxy", serverSide = "com.x4yi.x4ui.proxy.CommonProxy")
    public static CommonProxy proxy;
    public static Logger getLogger() {
        return X4UIMeta.getLogger();
    }
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Logger logger = event.getModLog();
        X4UIMeta.setLogger(logger);
        logger.info("X4UI {} Pre-Initialization on {} (VirtualThreads={}, LWJGL3={})...",
                VERSION,
                com.x4yi.x4ui.common.platform.PlatformBridge.getRuntimeDescription(),
                com.x4yi.x4ui.common.platform.PlatformBridge.isVirtualThreadsSupported(),
                com.x4yi.x4ui.common.platform.PlatformBridge.isLwjgl3());
        proxy.preInit(event);
    }
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Logger logger = X4UIMeta.getLogger();
        if (logger != null) logger.info("X4UI Initialization...");
        proxy.init(event);
    }
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Logger logger = X4UIMeta.getLogger();
        if (logger != null) logger.info("X4UI Post-Initialization...");
        proxy.postInit(event);
    }
    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        proxy.loadComplete(event);
    }
    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        UINetwork.onServerStopped();
    }
}