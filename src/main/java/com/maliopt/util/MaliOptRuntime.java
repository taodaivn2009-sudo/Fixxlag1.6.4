package com.maliopt.util;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class MaliOptRuntime {
    private static volatile int clientTick = 0;
    private static volatile int currentFps = 0;
    private static final Set<String> LOGGED_ERRORS = Collections.synchronizedSet(new HashSet<String>());

    private MaliOptRuntime() {
    }

    public static int getClientTick() {
        return clientTick;
    }

    public static int getCurrentFps() {
        return currentFps;
    }

    public static void setCurrentFps(int fps) {
        currentFps = fps;
    }

    public static void onClientTick() {
        clientTick++;
        if ((clientTick & 0xFF) == 0) {
            OcclusionCuller.periodicMaintenance(clientTick);
        }
    }

    public static void onWorldChanged() {
        OcclusionCuller.clearCaches();
        SmartAnimationController.clearCache();
    }

    public static void logOnceError(String moduleKey, Throwable t) {
        if (LOGGED_ERRORS.add(moduleKey)) {
            System.err.println("[MaliOptBTW] Safe fallback triggered in " + moduleKey + ": " + t);
            t.printStackTrace(System.err);
        }
    }
}
