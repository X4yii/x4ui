package com.x4yi.x4ui.client.gui.animation;

import com.x4yi.x4ui.common.X4UIMeta;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GuiAnimator {
    public enum Easing {
        LINEAR,
        EASE_IN,
        EASE_OUT,
        EASE_IN_OUT
    }

    private static final class AnimationTask {
        final WeakReference<Object> targetRef;
        final String property;
        final float startValue;
        final float endValue;
        final long startNanos;
        final long durationNanos;
        final Easing easing;
        final AnimationCallback callback;

        AnimationTask(Object target, String property, float startValue, float endValue, long durationMs, Easing easing, AnimationCallback callback) {
            this.targetRef = new WeakReference<>(target);
            this.property = property != null ? property : "";
            this.startValue = startValue;
            this.endValue = endValue;
            this.startNanos = System.nanoTime();
            this.durationNanos = Math.max(1L, durationMs) * 1_000_000L;
            this.easing = easing != null ? easing : Easing.LINEAR;
            this.callback = callback;
        }

        Object getTarget() { return targetRef.get(); }
    }

    public interface AnimationCallback {
        void onUpdate(float currentValue);
        default void onComplete() {}
    }

    private static final List<AnimationTask> activeAnimations = new ArrayList<>();

    public static void animate(Object target, String property, float startValue, float endValue, long durationMs, Easing easing, AnimationCallback callback) {
        if (target == null || callback == null) return;
        String normProp = property != null ? property : "";
        synchronized (activeAnimations) {
            activeAnimations.removeIf(task -> {
                Object t = task.getTarget();
                return t == null || (t == target && task.property.equals(normProp));
            });
            activeAnimations.add(new AnimationTask(target, normProp, startValue, endValue, durationMs, easing, callback));
        }
    }

    public static void cancel(Object target) {
        if (target == null) return;
        synchronized (activeAnimations) {
            activeAnimations.removeIf(task -> {
                Object t = task.getTarget();
                return t == null || t == target;
            });
        }
    }

    public static void cancel(Object target, String property) {
        if (target == null || property == null) return;
        synchronized (activeAnimations) {
            activeAnimations.removeIf(task -> {
                Object t = task.getTarget();
                return t == null || (t == target && Objects.equals(task.property, property));
            });
        }
    }

    public static int getActiveAnimationCount() {
        synchronized (activeAnimations) {
            return activeAnimations.size();
        }
    }

    public static void update() {
        List<AnimationTask> snapshot;
        synchronized (activeAnimations) {
            if (activeAnimations.isEmpty()) return;
            snapshot = new ArrayList<>(activeAnimations);
        }
        long nowNanos = System.nanoTime();
        List<AnimationTask> toRemove = null;
        for (int i = 0; i < snapshot.size(); i++) {
            AnimationTask task = snapshot.get(i);
            Object target = task.getTarget();
            if (target == null) {
                if (toRemove == null) toRemove = new ArrayList<>();
                toRemove.add(task);
                continue;
            }
            float progress = Math.max(0.0f, (float) (nowNanos - task.startNanos) / task.durationNanos);
            if (progress >= 1.0f) {
                try {
                    task.callback.onUpdate(task.endValue);
                    task.callback.onComplete();
                } catch (Exception e) {
                    if (X4UIMeta.getLogger() != null) {
                        X4UIMeta.getLogger().warn("Animation completion callback failed for property '{}'", task.property, e);
                    }
                }
                if (toRemove == null) toRemove = new ArrayList<>();
                toRemove.add(task);
            } else {
                float eased = applyEasing(progress, task.easing);
                float val = task.startValue + (task.endValue - task.startValue) * eased;
                try {
                    task.callback.onUpdate(val);
                } catch (Exception e) {
                    if (X4UIMeta.getLogger() != null) {
                        X4UIMeta.getLogger().warn("Animation update callback failed for property '{}'", task.property, e);
                    }
                    if (toRemove == null) toRemove = new ArrayList<>();
                    toRemove.add(task);
                }
            }
        }
        if (toRemove != null) {
            synchronized (activeAnimations) {
                activeAnimations.removeAll(toRemove);
            }
        }
    }

    public static void clearAnimations() {
        synchronized (activeAnimations) {
            activeAnimations.clear();
        }
    }

    private static float applyEasing(float t, Easing easing) {
        switch (easing) {
            case EASE_IN: return t * t;
            case EASE_OUT: return t * (2.0f - t);
            case EASE_IN_OUT: return t < 0.5f ? 2.0f * t * t : -1.0f + (4.0f - 2.0f * t) * t;
            case LINEAR:
            default: return t;
        }
    }
}
