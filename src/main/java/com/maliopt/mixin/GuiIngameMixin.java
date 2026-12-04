package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.LangHelper;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.FontRenderer;
import net.minecraft.src.Gui;
import net.minecraft.src.GuiIngame;
import net.minecraft.src.Minecraft;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiIngame.class)
public class GuiIngameMixin {
    @Shadow
    @Final
    private Minecraft mc;

    @Inject(method = "renderGameOverlay", at = @At("RETURN"))
    private void maliopt$renderFpsOverlay(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
        try {
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.showFpsOverlay || this.mc == null || this.mc.gameSettings == null) {
                return;
            }
            if (this.mc.gameSettings.hideGUI || this.mc.gameSettings.debugScreenState != 0) {
                return;
            }
            FontRenderer fr = this.mc.fontRenderer;
            if (fr == null) {
                return;
            }

            String text = LangHelper.translate("maliopt.hud.fps", Integer.valueOf(MaliOptRuntime.getCurrentFps()));
            int textW = fr.getStringWidth(text);
            int x = 4;
            int y = 4;
            int padX = 4;
            int padY = 2;

            Gui.drawRect(x, y, x + textW + padX * 2, y + fr.FONT_HEIGHT + padY * 2, 0xA0000000);
            Gui.drawRect(x, y, x + 2, y + fr.FONT_HEIGHT + padY * 2, 0xFF94E4D3);
            fr.drawStringWithShadow(text, x + padX + 1, y + padY, 0xFFE8FFF8);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("GuiIngameMixin.renderGameOverlay", t);
        }
    }
}
