package com.x4yi.x4ui.common.platform;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;

public final class PlatformBridge {
    private static final Object UNSAFE;
    private static final Method INVOKE_CLEANER;
    private static final boolean IS_CLEANROOM;
    private static final boolean IS_LWJGL3;
    private static final int JAVA_FEATURE_VERSION;

    static {
        Object unsafeObj = null;
        Method cleanerMethod = null;
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field f = unsafeClass.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            unsafeObj = f.get(null);
            cleanerMethod = unsafeClass.getMethod("invokeCleaner", ByteBuffer.class);
        } catch (Throwable ignored) {
        }
        UNSAFE = unsafeObj;
        INVOKE_CLEANER = cleanerMethod;
        IS_CLEANROOM = hasClass("com.cleanroommc.boot.Main") || hasClass("top.outlands.foundation.LaunchHandler");
        IS_LWJGL3 = hasClass("org.lwjgl.Version");
        JAVA_FEATURE_VERSION = detectJavaFeatureVersion();
    }

    private PlatformBridge() {}

    private static int detectJavaFeatureVersion() {
        String spec = System.getProperty("java.specification.version", "1.8");
        try {
            if (spec.startsWith("1.")) {
                return Integer.parseInt(spec.substring(2));
            }
            int dot = spec.indexOf('.');
            return Integer.parseInt(dot > 0 ? spec.substring(0, dot) : spec);
        } catch (NumberFormatException ignored) {
            return 8;
        }
    }

    public static int getJavaFeatureVersion() {
        return JAVA_FEATURE_VERSION;
    }

    public static boolean isVirtualThreadsSupported() {
        return false;
    }

    public static boolean isCleanroom() {
        return IS_CLEANROOM;
    }

    public static boolean isLwjgl3() {
        return IS_LWJGL3;
    }

    public static String getRuntimeDescription() {
        String env = IS_CLEANROOM ? "CleanroomMC" : "Forge 1.12.2";
        return env + " (Java " + JAVA_FEATURE_VERSION + ")";
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name, false, PlatformBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void cleanDirectBuffer(ByteBuffer buffer) {
        if (buffer == null || !buffer.isDirect()) return;
        if (UNSAFE != null && INVOKE_CLEANER != null) {
            try {
                INVOKE_CLEANER.invoke(UNSAFE, buffer);
                return;
            } catch (Throwable ignored) {
            }
        }
        try {
            Method cleanerMethod = buffer.getClass().getMethod("cleaner");
            cleanerMethod.setAccessible(true);
            Object cleaner = cleanerMethod.invoke(buffer);
            if (cleaner != null) {
                Method cleanMethod = cleaner.getClass().getMethod("clean");
                cleanMethod.setAccessible(true);
                cleanMethod.invoke(cleaner);
            }
        } catch (Throwable ignored) {
        }
    }
}
