package com.x4yi.x4ui.common.sync;

import com.x4yi.x4ui.common.State;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

public class StateContainerListener implements IContainerListener {
    private final Map<Integer, List<IntConsumer>> propertyListeners = new ConcurrentHashMap<>();

    public void bindProperty(int id, State<Integer> state) {
        if (state == null) return;
        propertyListeners.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(state::set);
    }

    public void bindBooleanProperty(int id, State<Boolean> state) {
        if (state == null) return;
        propertyListeners.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(val -> state.set(val != 0));
    }

    public void bindFloatProperty(int id, State<Float> state, float scale) {
        if (state == null) return;
        if (scale == 0.0f || !Float.isFinite(scale)) {
            throw new IllegalArgumentException("Scale must be finite and non-zero");
        }
        propertyListeners.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(val -> {
            float scaled = val / scale;
            if (Float.isFinite(scaled)) {
                state.set(scaled);
            }
        });
    }

    public void bind32BitProperty(int lowId, int highId, State<Integer> state) {
        if (state == null) return;
        if (lowId == highId) {
            throw new IllegalArgumentException("lowId and highId must be distinct");
        }
        Property32Binding binding = new Property32Binding(state::set);
        propertyListeners.computeIfAbsent(lowId, k -> new CopyOnWriteArrayList<>()).add(binding::updateLow);
        propertyListeners.computeIfAbsent(highId, k -> new CopyOnWriteArrayList<>()).add(binding::updateHigh);
    }

    public void bindFloat32Property(int lowId, int highId, State<Float> state) {
        if (state == null) return;
        if (lowId == highId) {
            throw new IllegalArgumentException("lowId and highId must be distinct");
        }
        Property32Binding binding = new Property32Binding(bits -> {
            float val = Float.intBitsToFloat(bits);
            if (Float.isFinite(val)) {
                state.set(val);
            }
        });
        propertyListeners.computeIfAbsent(lowId, k -> new CopyOnWriteArrayList<>()).add(binding::updateLow);
        propertyListeners.computeIfAbsent(highId, k -> new CopyOnWriteArrayList<>()).add(binding::updateHigh);
    }

    private static final class Property32Binding {
        private final IntConsumer consumer;
        private int currentLow;
        private int currentHigh;
        private boolean hasLow = false;
        private boolean hasHigh = false;

        Property32Binding(IntConsumer consumer) {
            this.consumer = consumer;
        }

        synchronized void updateLow(int val) {
            this.currentLow = val & 0xFFFF;
            this.hasLow = true;
            tryEmit();
        }

        synchronized void updateHigh(int val) {
            this.currentHigh = val & 0xFFFF;
            this.hasHigh = true;
            tryEmit();
        }

        private void tryEmit() {
            if (hasLow && hasHigh) {
                int combined = (currentHigh << 16) | currentLow;
                consumer.accept(combined);
            }
        }
    }

    @Override
    public void sendWindowProperty(Container containerIn, int varToUpdate, int newValue) {
        List<IntConsumer> listeners = propertyListeners.get(varToUpdate);
        if (listeners != null) {
            for (IntConsumer listener : listeners) {
                listener.accept(newValue);
            }
        }
    }

    @Override
    public void sendAllContents(Container containerToSend, NonNullList<ItemStack> itemsList) {}

    @Override
    public void sendSlotContents(Container containerToSend, int slotInd, ItemStack stack) {}

    @Override
    public void sendAllWindowProperties(Container containerIn, IInventory inventory) {
        if (inventory == null) return;
        int fieldCount = inventory.getFieldCount();
        for (int i = 0; i < fieldCount; i++) {
            sendWindowProperty(containerIn, i, inventory.getField(i));
        }
    }

    public void clear() {
        propertyListeners.clear();
    }
}
