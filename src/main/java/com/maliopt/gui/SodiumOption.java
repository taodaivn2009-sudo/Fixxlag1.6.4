package com.maliopt.gui;

import com.maliopt.util.LangHelper;

/**
 * Metadata and control callbacks for a single row in the Sodium-style Video Settings screen.
 * Stores translation keys only; all strings are resolved dynamically via LangHelper.
 */
public abstract class SodiumOption {
    public enum ControlType {
        TOGGLE,
        CYCLE,
        SLIDER,
        ACTION
    }

    public enum Impact {
        LOW("maliopt.impact.low", 0xFF55FF55),
        MEDIUM("maliopt.impact.medium", 0xFFFFFF55),
        HIGH("maliopt.impact.high", 0xFFFFAA00),
        VERY_HIGH("maliopt.impact.very_high", 0xFFFF5555);

        public final String langKey;
        public final int color;

        Impact(String langKey, int color) {
            this.langKey = langKey;
            this.color = color;
        }
    }

    private final String nameKey;
    private final String descKey;
    private final ControlType controlType;
    private final Impact impact;
    private final boolean requiresChunkReload;

    protected SodiumOption(String nameKey, String descKey, ControlType controlType,
                           Impact impact, boolean requiresChunkReload) {
        this.nameKey = nameKey;
        this.descKey = descKey;
        this.controlType = controlType;
        this.impact = impact;
        this.requiresChunkReload = requiresChunkReload;
    }

    public String getTitle() {
        return LangHelper.translate(this.nameKey);
    }

    public String getDescription() {
        return LangHelper.translate(this.descKey);
    }

    public ControlType getControlType() {
        return this.controlType;
    }

    public Impact getImpact() {
        return this.impact;
    }

    public boolean requiresChunkReload() {
        return this.requiresChunkReload;
    }

    public abstract boolean isModified();

    public abstract String getValueText();

    public boolean getToggleState() {
        return false;
    }

    public float getSliderFraction() {
        return 0.0F;
    }

    public void setSliderFraction(float fraction) {
    }

    public void onClick(int mouseButton) {
    }
}
