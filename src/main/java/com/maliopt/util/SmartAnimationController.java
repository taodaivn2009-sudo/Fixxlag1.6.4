package com.maliopt.util;

import com.maliopt.config.MaliOptConfig;
import net.minecraft.src.TextureAtlasSprite;
import net.minecraft.src.TextureClock;
import net.minecraft.src.TextureCompass;

import java.util.IdentityHashMap;
import java.util.Locale;

public final class SmartAnimationController {
    private static final int CAT_WATER = 0;
    private static final int CAT_LAVA = 1;
    private static final int CAT_FIRE = 2;
    private static final int CAT_PORTAL = 3;
    private static final int CAT_CLOCK_COMPASS = 4;
    private static final int CAT_OTHER = 5;

    private static final IdentityHashMap<TextureAtlasSprite, Integer> CATEGORY_CACHE = new IdentityHashMap<TextureAtlasSprite, Integer>(64);

    private SmartAnimationController() {
    }

    public static void clearCache() {
        CATEGORY_CACHE.clear();
    }

    public static boolean shouldUpdateSprite(TextureAtlasSprite sprite) {
        if (sprite == null) {
            return true;
        }
        MaliOptConfig.ensureLoaded();
        if (!MaliOptConfig.masterOptimizationEnabled || !MaliOptConfig.smartAnimationsEnabled) {
            return true;
        }

        int category = getCategory(sprite);
        if (!isCategoryEnabled(category)) {
            return false;
        }

        int interval = MaliOptConfig.animIntervalTicks;
        if (interval <= 1) {
            return true;
        }
        return (MaliOptRuntime.getClientTick() % interval) == 0;
    }

    private static boolean isCategoryEnabled(int category) {
        switch (category) {
            case CAT_WATER:
                return MaliOptConfig.animWater;
            case CAT_LAVA:
                return MaliOptConfig.animLava;
            case CAT_FIRE:
                return MaliOptConfig.animFire;
            case CAT_PORTAL:
                return MaliOptConfig.animPortal;
            case CAT_CLOCK_COMPASS:
                return MaliOptConfig.animClockCompass;
            default:
                return MaliOptConfig.animOther;
        }
    }

    private static int getCategory(TextureAtlasSprite sprite) {
        Integer cached = CATEGORY_CACHE.get(sprite);
        if (cached != null) {
            return cached.intValue();
        }
        int cat = classify(sprite);
        if (CATEGORY_CACHE.size() > 512) {
            CATEGORY_CACHE.clear();
        }
        CATEGORY_CACHE.put(sprite, Integer.valueOf(cat));
        return cat;
    }

    private static int classify(TextureAtlasSprite sprite) {
        if (sprite instanceof TextureClock || sprite instanceof TextureCompass) {
            return CAT_CLOCK_COMPASS;
        }
        String rawName = sprite.getIconName();
        if (rawName == null) {
            return CAT_OTHER;
        }
        String name = rawName.toLowerCase(Locale.ROOT);
        if (name.contains("clock") || name.contains("compass")) {
            return CAT_CLOCK_COMPASS;
        }
        if (name.contains("water")) {
            return CAT_WATER;
        }
        if (name.contains("lava")) {
            return CAT_LAVA;
        }
        if (name.contains("fire") || name.contains("flame") || name.contains("ember") || name.contains("campfire")) {
            return CAT_FIRE;
        }
        if (name.contains("portal")) {
            return CAT_PORTAL;
        }
        return CAT_OTHER;
    }
}
