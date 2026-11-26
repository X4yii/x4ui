package com.x4yi.x4ui.client.gui;

import com.x4yi.x4ui.common.X4UIMeta;
import com.x4yi.x4ui.client.gui.base.GuiBaseScreen;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@SideOnly(Side.CLIENT)
public final class ScreenRegistry {
    private static final Map<String, Function<NBTTagCompound, GuiScreen>> FACTORIES = new ConcurrentHashMap<>();

    private ScreenRegistry() {}

    public static void registerScreen(String screenId, Function<NBTTagCompound, GuiBaseScreen> factory) {
        if (screenId == null || screenId.isEmpty() || factory == null) return;
        register(screenId, factory::apply);
    }

    public static void register(String screenId, Function<NBTTagCompound, GuiScreen> factory) {
        if (screenId == null || screenId.isEmpty() || factory == null) return;
        if (FACTORIES.put(screenId, factory) != null && X4UIMeta.getLogger() != null) {
            X4UIMeta.getLogger().warn("Overwriting registered screen factory for id '{}'", screenId);
        }
    }

    public static void unregister(String screenId) {
        if (screenId != null) FACTORIES.remove(screenId);
    }

    public static boolean has(String screenId) {
        return screenId != null && FACTORIES.containsKey(screenId);
    }

    @Nullable
    public static GuiScreen create(String screenId, @Nullable NBTTagCompound payload) {
        if (screenId == null || screenId.isEmpty()) return null;
        Function<NBTTagCompound, GuiScreen> factory = FACTORIES.get(screenId);
        if (factory == null) {
            if (X4UIMeta.getLogger() != null) {
                X4UIMeta.getLogger().warn("No client screen factory registered for server openScreen id '{}'", screenId);
            }
            return null;
        }
        return factory.apply(payload != null ? payload : new NBTTagCompound());
    }
}
