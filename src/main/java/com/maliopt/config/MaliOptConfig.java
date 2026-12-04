package com.maliopt.config;

import com.maliopt.MaliOptClientMod;
import com.maliopt.util.OcclusionCuller;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class MaliOptConfig {
    public static final int[] ANIM_INTERVAL_VALUES = new int[]{1, 2, 3, 4, 5, 8, 10};

    // Global / Advanced
    public static boolean masterOptimizationEnabled = true;
    public static boolean showFpsOverlay = false;

    // Module 1: Smart Animations
    public static boolean smartAnimationsEnabled = true;
    public static int animIntervalTicks = 3;
    public static boolean animWater = true;
    public static boolean animLava = true;
    public static boolean animFire = true;
    public static boolean animPortal = true;
    public static boolean animClockCompass = true;
    public static boolean animOther = true;

    // Module 2: Granular Limits & Chunk Update Budget
    public static boolean entityLimitEnabled = true;
    public static int entityRenderDistance = 48;
    public static boolean tileEntityLimitEnabled = true;
    public static int tileEntityRenderDistance = 48;

    public static boolean particleLimitEnabled = true;
    public static int maxParticles = 300;
    public static boolean disableRainParticles = true;
    public static boolean disableBlockBreakParticles = false;
    public static boolean disableSmokeFireParticles = false;

    public static boolean entityShadowsEnabled = false;

    public static boolean chunkBudgetEnabled = true;
    public static int chunkUpdateBudget = 2; // 0 = unlimited, 1..8 = max chunks rebuilt per frame

    // Module 3: Cull Leaves
    public static boolean cullLeavesEnabled = true;

    // Module 4: Entity & TileEntity Occlusion Culling
    public static boolean entityOcclusionEnabled = true;
    public static boolean tileEntityOcclusionEnabled = true;
    public static int occlusionCacheTicks = 3; // 2..4 ticks

    private static volatile boolean loaded = false;

    private MaliOptConfig() {
    }

    public static void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    public static Path getConfigPath() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            if (configDir != null) {
                return configDir.resolve(MaliOptClientMod.MOD_ID + ".properties");
            }
        } catch (Throwable ignored) {
            // Fallback below
        }
        return Paths.get("config", MaliOptClientMod.MOD_ID + ".properties");
    }

    public static void applyDefaults() {
        masterOptimizationEnabled = true;
        showFpsOverlay = false;

        smartAnimationsEnabled = true;
        animIntervalTicks = 3;
        animWater = true;
        animLava = true;
        animFire = true;
        animPortal = true;
        animClockCompass = true;
        animOther = true;

        entityLimitEnabled = true;
        entityRenderDistance = 48;
        tileEntityLimitEnabled = true;
        tileEntityRenderDistance = 48;

        particleLimitEnabled = true;
        maxParticles = 300;
        disableRainParticles = true;
        disableBlockBreakParticles = false;
        disableSmokeFireParticles = false;

        entityShadowsEnabled = false;

        chunkBudgetEnabled = true;
        chunkUpdateBudget = 2;

        cullLeavesEnabled = true;

        entityOcclusionEnabled = true;
        tileEntityOcclusionEnabled = true;
        occlusionCacheTicks = 3;
    }

    public static void resetDefaults() {
        applyDefaults();
        OcclusionCuller.clearCaches();
        save();
    }

    public static synchronized void load() {
        applyDefaults();
        Path path = getConfigPath();
        if (!Files.exists(path)) {
            loaded = true;
            save();
            return;
        }

        Properties props = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            System.err.println("[MaliOptBTW] Failed to read config " + path + ": " + e.getMessage());
            loaded = true;
            return;
        }

        masterOptimizationEnabled = getBool(props, "masterOptimizationEnabled", masterOptimizationEnabled);
        showFpsOverlay = getBool(props, "showFpsOverlay", showFpsOverlay);

        smartAnimationsEnabled = getBool(props, "smartAnimationsEnabled", smartAnimationsEnabled);
        animIntervalTicks = snapAnimInterval(getInt(props, "animIntervalTicks", animIntervalTicks));
        animWater = getBool(props, "animWater", animWater);
        animLava = getBool(props, "animLava", animLava);
        animFire = getBool(props, "animFire", animFire);
        animPortal = getBool(props, "animPortal", animPortal);
        animClockCompass = getBool(props, "animClockCompass", animClockCompass);
        animOther = getBool(props, "animOther", animOther);

        entityLimitEnabled = getBool(props, "entityLimitEnabled", entityLimitEnabled);
        entityRenderDistance = clamp(getInt(props, "entityRenderDistance", entityRenderDistance), 16, 128);
        tileEntityLimitEnabled = getBool(props, "tileEntityLimitEnabled", tileEntityLimitEnabled);
        tileEntityRenderDistance = clamp(getInt(props, "tileEntityRenderDistance", tileEntityRenderDistance), 16, 128);

        particleLimitEnabled = getBool(props, "particleLimitEnabled", particleLimitEnabled);
        maxParticles = clamp(getInt(props, "maxParticles", maxParticles), 50, 2000);
        disableRainParticles = getBool(props, "disableRainParticles", disableRainParticles);
        disableBlockBreakParticles = getBool(props, "disableBlockBreakParticles", disableBlockBreakParticles);
        disableSmokeFireParticles = getBool(props, "disableSmokeFireParticles", disableSmokeFireParticles);

        entityShadowsEnabled = getBool(props, "entityShadowsEnabled", entityShadowsEnabled);

        chunkBudgetEnabled = getBool(props, "chunkBudgetEnabled", chunkBudgetEnabled);
        chunkUpdateBudget = clamp(getInt(props, "chunkUpdateBudget", chunkUpdateBudget), 0, 8);

        cullLeavesEnabled = getBool(props, "cullLeavesEnabled", cullLeavesEnabled);

        entityOcclusionEnabled = getBool(props, "entityOcclusionEnabled", entityOcclusionEnabled);
        tileEntityOcclusionEnabled = getBool(props, "tileEntityOcclusionEnabled", tileEntityOcclusionEnabled);
        occlusionCacheTicks = clamp(getInt(props, "occlusionCacheTicks", occlusionCacheTicks), 2, 4);

        loaded = true;
    }

    public static synchronized void save() {
        Path path = getConfigPath();
        try {
            Path parent = path.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                w.write("# MaliOptBTW Configuration (Minecraft 1.6.4 + BTW CE 3.1.1 - Mali-G68/GL4ES)\n");
                w.write("# Global & Advanced\n");
                writeProp(w, "masterOptimizationEnabled", masterOptimizationEnabled);
                writeProp(w, "showFpsOverlay", showFpsOverlay);

                w.write("\n# Module 1: Smart Animations\n");
                writeProp(w, "smartAnimationsEnabled", smartAnimationsEnabled);
                writeProp(w, "animIntervalTicks", animIntervalTicks);
                writeProp(w, "animWater", animWater);
                writeProp(w, "animLava", animLava);
                writeProp(w, "animFire", animFire);
                writeProp(w, "animPortal", animPortal);
                writeProp(w, "animClockCompass", animClockCompass);
                writeProp(w, "animOther", animOther);

                w.write("\n# Module 2: Granular Render Limits & Chunk Update Budget\n");
                writeProp(w, "entityLimitEnabled", entityLimitEnabled);
                writeProp(w, "entityRenderDistance", entityRenderDistance);
                writeProp(w, "tileEntityLimitEnabled", tileEntityLimitEnabled);
                writeProp(w, "tileEntityRenderDistance", tileEntityRenderDistance);
                writeProp(w, "particleLimitEnabled", particleLimitEnabled);
                writeProp(w, "maxParticles", maxParticles);
                writeProp(w, "disableRainParticles", disableRainParticles);
                writeProp(w, "disableBlockBreakParticles", disableBlockBreakParticles);
                writeProp(w, "disableSmokeFireParticles", disableSmokeFireParticles);
                writeProp(w, "entityShadowsEnabled", entityShadowsEnabled);
                writeProp(w, "chunkBudgetEnabled", chunkBudgetEnabled);
                writeProp(w, "chunkUpdateBudget", chunkUpdateBudget);

                w.write("\n# Module 3: Cull Leaves\n");
                writeProp(w, "cullLeavesEnabled", cullLeavesEnabled);

                w.write("\n# Module 4: Entity & TileEntity Occlusion Culling\n");
                writeProp(w, "entityOcclusionEnabled", entityOcclusionEnabled);
                writeProp(w, "tileEntityOcclusionEnabled", tileEntityOcclusionEnabled);
                writeProp(w, "occlusionCacheTicks", occlusionCacheTicks);
            }
        } catch (IOException e) {
            System.err.println("[MaliOptBTW] Failed to save config " + path + ": " + e.getMessage());
        }
    }

    public static int getAnimIntervalIndex() {
        for (int i = 0; i < ANIM_INTERVAL_VALUES.length; i++) {
            if (ANIM_INTERVAL_VALUES[i] == animIntervalTicks) {
                return i;
            }
        }
        return 2; // 3 ticks
    }

    public static void cycleAnimInterval() {
        int next = (getAnimIntervalIndex() + 1) % ANIM_INTERVAL_VALUES.length;
        animIntervalTicks = ANIM_INTERVAL_VALUES[next];
        save();
    }

    public static int snapAnimInterval(int raw) {
        int best = ANIM_INTERVAL_VALUES[0];
        int bestDist = Math.abs(raw - best);
        for (int v : ANIM_INTERVAL_VALUES) {
            int d = Math.abs(raw - v);
            if (d < bestDist) {
                bestDist = d;
                best = v;
            }
        }
        return best;
    }

    private static void writeProp(BufferedWriter w, String key, Object value) throws IOException {
        w.write(key);
        w.write('=');
        w.write(String.valueOf(value));
        w.write('\n');
    }

    private static boolean getBool(Properties props, String key, boolean def) {
        String val = props.getProperty(key);
        if (val == null) {
            return def;
        }
        return Boolean.parseBoolean(val.trim());
    }

    private static int getInt(Properties props, String key, int def) {
        String val = props.getProperty(key);
        if (val == null) {
            return def;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static int clamp(int val, int min, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }
}
