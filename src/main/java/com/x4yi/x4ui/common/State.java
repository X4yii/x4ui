package com.x4yi.x4ui.common;


import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public class State<T> {
    private volatile T value;
    private volatile long version = 0L;
    private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();
    private Object upstreamRef;
    private Runnable upstreamUnbinder;

    public State(T initialValue) {
        this.value = initialValue;
    }

    public T get() {
        return value;
    }

    public void set(T newValue) {
        long targetVersion;
        synchronized (this) {
            if (Objects.equals(this.value, newValue)) {
                return;
            }
            this.value = newValue;
            targetVersion = ++this.version;
        }
        List<Consumer<T>> dead = null;
        for (Consumer<T> listener : listeners) {
            if (listener instanceof WeakListener && ((WeakListener<?>) listener).isDead()) {
                if (dead == null) dead = new ArrayList<>(4);
                dead.add(listener);
            } else {
                if (this.version != targetVersion) {
                    break;
                }
                try {
                    listener.accept(newValue);
                } catch (Exception e) {
                    if (X4UIMeta.getLogger() != null) {
                        X4UIMeta.getLogger().warn("State listener threw exception", e);
                    }
                }
            }
        }
        if (dead != null) {
            listeners.removeAll(dead);
        }
    }

    @SuppressWarnings("unchecked")
    public <R> State<R> map(Function<T, R> mapper) {
        State<R> mappedState = new State<>(mapper.apply(this.value));
        mappedState.upstreamRef = this;
        WeakListener<T> weakListener = new WeakListener<>(mappedState, (target, val) -> {
            ((State<R>) target).set(mapper.apply(val));
        });
        this.addListener(weakListener);
        mappedState.upstreamUnbinder = () -> this.removeListener(weakListener);
        return mappedState;
    }

    public Runnable addListenerWithUnbinder(Consumer<T> listener) {
        addListener(listener);
        return () -> removeListener(listener);
    }

    public void addListener(Consumer<T> listener) {
        if (listener == null) return;
        this.listeners.add(listener);
    }

    public void removeListener(Consumer<T> listener) {
        this.listeners.remove(listener);
    }

    public void clearListeners() {
        this.listeners.clear();
    }

    public void dispose() {
        clearListeners();
        Runnable unbinder = this.upstreamUnbinder;
        this.upstreamUnbinder = null;
        this.upstreamRef = null;
        if (unbinder != null) {
            unbinder.run();
        }
    }

    public static class WeakListener<T> implements Consumer<T> {
        private final WeakReference<?> targetRef;
        private final BiConsumer<Object, T> handler;

        @SuppressWarnings("unchecked")
        public <Target> WeakListener(Target target, BiConsumer<Target, T> handler) {
            this.targetRef = new WeakReference<>(target);
            this.handler = (BiConsumer<Object, T>) handler;
        }

        @Override
        public void accept(T val) {
            Object target = targetRef.get();
            if (target != null) {
                handler.accept(target, val);
            }
        }

        public boolean isDead() {
            return targetRef.get() == null;
        }
    }
}
