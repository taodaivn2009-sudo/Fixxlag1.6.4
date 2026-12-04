package com.maliopt.mixin;

import com.maliopt.gui.GuiMaliOptSettings;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.GuiButton;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.GuiVideoSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiVideoSettings.class)
public abstract class GuiVideoSettingsMixin extends GuiScreen {
    @Unique
    private static final int MALIOPT_BUTTON_ID = 77401;

    @Shadow
    private boolean is64bit;

    @SuppressWarnings("unchecked")
    @Inject(method = "initGui", at = @At("RETURN"))
    private void maliopt$addSettingsButton(CallbackInfo ci) {
        try {
            int offset = this.is64bit ? -8 : -21;
            // In MC 1.6.4 + BTW CE 3.1.1, videoOptions has 15 items (indices 0..14).
            // Index 15 (right column, row 7) is empty by default.
            int btnW = 150;
            int btnH = 20;
            int candX = this.width / 2 + 5;
            int candY = this.height / 7 + offset + 24 * 7;

            if (maliopt$overlapsExisting(candX, candY, btnW, btnH)) {
                // Fallback next to the Done button (width/2 - 100 .. width/2 + 100)
                btnW = 90;
                candX = this.width / 2 + 106;
                candY = this.height / 6 + 178;
                if (candX + btnW > this.width - 4 || maliopt$overlapsExisting(candX, candY, btnW, btnH)) {
                    // Final fallback: top-right corner
                    candX = this.width - btnW - 6;
                    candY = 6;
                }
            }

            this.buttonList.add(new GuiButton(MALIOPT_BUTTON_ID, candX, candY, btnW, btnH, "MaliOpt..."));
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("GuiVideoSettingsMixin.initGui", t);
        }
    }

    @Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
    private void maliopt$onActionPerformed(GuiButton button, CallbackInfo ci) {
        try {
            if (button != null && button.enabled && button.id == MALIOPT_BUTTON_ID) {
                this.mc.displayGuiScreen(new GuiMaliOptSettings(this));
                ci.cancel();
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("GuiVideoSettingsMixin.actionPerformed", t);
        }
    }

    @Unique
    private boolean maliopt$overlapsExisting(int x, int y, int w, int h) {
        if (this.buttonList == null) {
            return false;
        }
        for (int i = 0; i < this.buttonList.size(); i++) {
            Object obj = this.buttonList.get(i);
            if (obj instanceof GuiButton) {
                GuiButton other = (GuiButton) obj;
                boolean hitX = x < other.xPosition + other.width && x + w > other.xPosition;
                boolean hitY = y < other.yPosition + other.height && y + h > other.yPosition;
                if (hitX && hitY) {
                    return true;
                }
            }
        }
        return false;
    }
}
