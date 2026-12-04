package com.maliopt.mixin;

import com.maliopt.gui.GuiSodiumVideoSettings;
import com.maliopt.util.LangHelper;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.GameSettings;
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

    @Shadow
    private GuiScreen parentGuiScreen;

    @Shadow
    private GameSettings guiGameSettings;

    @SuppressWarnings("unchecked")
    @Inject(method = "initGui", at = @At("RETURN"))
    private void maliopt$addSodiumUiButton(CallbackInfo ci) {
        try {
            int offset = this.is64bit ? -8 : -21;
            int btnW = 150;
            int btnH = 20;
            int candX = this.width / 2 + 5;
            int candY = this.height / 7 + offset + 24 * 7;

            if (maliopt$overlapsExisting(candX, candY, btnW, btnH)) {
                btnW = 100;
                candX = this.width / 2 + 106;
                candY = this.height / 6 + 178;
                if (candX + btnW > this.width - 4 || maliopt$overlapsExisting(candX, candY, btnW, btnH)) {
                    candX = this.width - btnW - 6;
                    candY = 6;
                }
            }

            String label = LangHelper.translate("maliopt.button.sodium_ui");
            this.buttonList.add(new GuiButton(MALIOPT_BUTTON_ID, candX, candY, btnW, btnH, label));
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("GuiVideoSettingsMixin.initGui", t);
        }
    }

    @Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
    private void maliopt$onActionPerformed(GuiButton button, CallbackInfo ci) {
        try {
            if (button != null && button.enabled && button.id == MALIOPT_BUTTON_ID) {
                GuiSodiumVideoSettings.bypassCustomGui = false;
                this.mc.displayGuiScreen(new GuiSodiumVideoSettings(this.parentGuiScreen, this.guiGameSettings));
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
