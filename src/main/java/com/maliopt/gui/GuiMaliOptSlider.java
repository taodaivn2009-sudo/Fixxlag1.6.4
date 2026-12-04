package com.maliopt.gui;

import net.minecraft.src.GuiButton;
import net.minecraft.src.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Custom native-style MC 1.6.4 slider widget (OpenGL 1.5/2.1 compatible via GL4ES).
 * Supports both dragging and direct clicking, saving changes immediately.
 */
public class GuiMaliOptSlider extends GuiButton {
    public interface ValueCallback {
        void onValueChanged(int value);
        String formatLabel(int value);
    }

    private final int minValue;
    private final int maxValue;
    private final int step;
    private final ValueCallback callback;
    private float sliderFraction;
    private int currentValue;
    private boolean dragging = false;

    public GuiMaliOptSlider(int id, int x, int y, int width, int height,
                            int minValue, int maxValue, int step, int initialValue,
                            ValueCallback callback) {
        super(id, x, y, width, height, "");
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.step = Math.max(1, step);
        this.callback = callback;
        this.currentValue = snap(initialValue);
        this.sliderFraction = toFraction(this.currentValue);
        this.displayString = callback.formatLabel(this.currentValue);
    }

    @Override
    protected int getHoverState(boolean isMouseOver) {
        return 0;
    }

    @Override
    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
        if (!this.drawButton) {
            return;
        }
        if (this.dragging) {
            updateFromMouseX(mouseX);
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        int knobX = this.xPosition + (int) (this.sliderFraction * (float) (this.width - 8));
        this.drawTexturedModalRect(knobX, this.yPosition, 0, 66, 4, 20);
        this.drawTexturedModalRect(knobX + 4, this.yPosition, 196, 66, 4, 20);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (super.mousePressed(mc, mouseX, mouseY)) {
            this.dragging = true;
            updateFromMouseX(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        this.dragging = false;
    }

    private void updateFromMouseX(int mouseX) {
        float frac = (float) (mouseX - (this.xPosition + 4)) / (float) (this.width - 8);
        if (frac < 0.0F) frac = 0.0F;
        if (frac > 1.0F) frac = 1.0F;

        int raw = this.minValue + Math.round(frac * (float) (this.maxValue - this.minValue));
        int snapped = snap(raw);
        this.sliderFraction = toFraction(snapped);
        if (snapped != this.currentValue) {
            this.currentValue = snapped;
            this.callback.onValueChanged(snapped);
        }
        this.displayString = this.callback.formatLabel(this.currentValue);
    }

    private int snap(int value) {
        int clamped = Math.max(this.minValue, Math.min(this.maxValue, value));
        int offset = clamped - this.minValue;
        int snappedOffset = Math.round((float) offset / (float) this.step) * this.step;
        return Math.max(this.minValue, Math.min(this.maxValue, this.minValue + snappedOffset));
    }

    private float toFraction(int value) {
        if (this.maxValue <= this.minValue) {
            return 0.0F;
        }
        return (float) (value - this.minValue) / (float) (this.maxValue - this.minValue);
    }
}
