package com.x4yi.x4ui.proxy;

import com.x4yi.x4ui.common.network.ClientSessionTracker;
import com.x4yi.x4ui.common.network.NetworkClientHandler;
import com.x4yi.x4ui.common.network.RpcResult;
import com.x4yi.x4ui.common.network.UINetwork;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import java.util.Map;

public class CommonProxy implements NetworkClientHandler {
    public void preInit(FMLPreInitializationEvent event) {
        UINetwork.setClientHandler(this);
        UINetwork.init();
        MinecraftForge.EVENT_BUS.register(ClientSessionTracker.INSTANCE);
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    public void loadComplete(FMLLoadCompleteEvent event) {
    }

    public void handleClientHandshake(String serverVersion) {
    }

    public void handleClientStateSync(String key, Object value) {
    }

    public void handleClientStateBatch(Map<String, Object> entries) {
    }

    public void handleClientCommand(byte command, String targetId, NBTTagCompound payload) {
    }

    public void handleClientRpcResponse(long requestId, RpcResult result) {
    }
}
