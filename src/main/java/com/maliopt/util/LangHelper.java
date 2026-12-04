package com.maliopt.util;

import com.maliopt.MaliOptClientMod;
import net.minecraft.src.I18n;
import net.minecraft.src.Language;
import net.minecraft.src.LanguageManager;
import net.minecraft.src.Minecraft;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.Map;

/**
 * Dynamic localization helper for Minecraft 1.6.4 + Legacy Fabric.
 * Supports live language switching (vi_VN / en_US) with automatic JAR fallback loading
 * so translations never break even if vanilla I18n does not index mod .lang files.
 */
public final class LangHelper {
    private static final String LANG_BASE_PATH = "/assets/" + MaliOptClientMod.MOD_ID + "/lang/";

    private static final Map<String, String> ENGLISH_MAP = new HashMap<String, String>();
    private static final Map<String, String> ACTIVE_MAP = new HashMap<String, String>();
    private static volatile boolean englishLoaded = false;
    private static volatile String loadedLangCode = "";

    private LangHelper() {
    }

    public static String getCurrentLanguageCode() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null) {
                LanguageManager lm = mc.getLanguageManager();
                if (lm != null) {
                    Language current = lm.getCurrentLanguage();
                    if (current != null && current.getLanguageCode() != null && !current.getLanguageCode().isEmpty()) {
                        return current.getLanguageCode();
                    }
                }
                if (mc.gameSettings != null && mc.gameSettings.language != null && !mc.gameSettings.language.isEmpty()) {
                    return mc.gameSettings.language;
                }
            }
        } catch (Throwable ignored) {
            // Fall through to default
        }
        return "en_US";
    }

    public static boolean isVietnamese(String langCode) {
        if (langCode == null) {
            return false;
        }
        String lower = langCode.toLowerCase(Locale.ROOT);
        return lower.equals("vi_vn") || lower.startsWith("vi_") || lower.equals("vi");
    }

    public static String translate(String key) {
        if (key == null) {
            return "";
        }
        String langCode = getCurrentLanguageCode();
        ensureLoadedFor(langCode);

        String resolved = resolveRaw(key, langCode);
        return resolved != null ? resolved : key;
    }

    public static String translate(String key, Object... args) {
        String pattern = translate(key);
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return String.format(Locale.ROOT, pattern, args);
        } catch (IllegalFormatException e) {
            return pattern;
        }
    }

    private static String resolveRaw(String key, String langCode) {
        String engVal = ENGLISH_MAP.get(key);
        String activeVal = ACTIVE_MAP.get(key);

        // Try Minecraft's I18n first (respects custom resource pack overrides)
        try {
            String mcVal = I18n.getString(key);
            if (mcVal != null && !mcVal.equals(key)) {
                // If game language is Vietnamese but MC I18n fell back to English, prefer our bundled vi_VN translation
                if (isVietnamese(langCode) && activeVal != null && mcVal.equals(engVal)) {
                    return activeVal;
                }
                return mcVal;
            }
        } catch (Throwable ignored) {
            // Fall back to JAR-bundled .lang map
        }

        if (activeVal != null) {
            return activeVal;
        }
        if (engVal != null) {
            return engVal;
        }
        return key;
    }

    private static void ensureLoadedFor(String langCode) {
        String normalized = isVietnamese(langCode) ? "vi_VN" : "en_US";
        if (englishLoaded && normalized.equals(loadedLangCode)) {
            return;
        }
        synchronized (LangHelper.class) {
            if (!englishLoaded) {
                ENGLISH_MAP.clear();
                loadLangFile(LANG_BASE_PATH + "en_US.lang", ENGLISH_MAP);
                englishLoaded = true;
            }
            if (!normalized.equals(loadedLangCode)) {
                ACTIVE_MAP.clear();
                if ("vi_VN".equals(normalized)) {
                    loadLangFile(LANG_BASE_PATH + "vi_VN.lang", ACTIVE_MAP);
                } else {
                    ACTIVE_MAP.putAll(ENGLISH_MAP);
                }
                loadedLangCode = normalized;
            }
        }
    }

    private static void loadLangFile(String resourcePath, Map<String, String> target) {
        InputStream stream = LangHelper.class.getResourceAsStream(resourcePath);
        if (stream == null) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq > 0) {
                    String k = line.substring(0, eq).trim();
                    String v = line.substring(eq + 1);
                    if (!k.isEmpty()) {
                        target.put(k, v);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[MaliOptBTW] Failed to load language resource " + resourcePath + ": " + e.getMessage());
        }
    }
}
