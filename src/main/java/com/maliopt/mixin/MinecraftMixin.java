package com.maliopt.mixin;

import com.maliopt.gui.GuiSodiumVideoSettings;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.GameSettings;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.GuiVideoSettings;
import net.minecraft.src.Minecraft;
import net.minecraft.src.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    private static int debugFPS;

    @Inject(method = "runTick", at = @At("HEAD"))
    private void maliopt$onClientTick(CallbackInfo ci) {
        try {
            MaliOptRuntime.setCurrentFps(debugFPS);
            MaliOptRuntime.onClientTick();
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("MinecraftMixin.runTick", t);
        }
    }

    @Inject(method = "loadWorld(Lnet/minecraft/src/WorldClient;Ljava/lang/String;)V", at = @At("HEAD"))
    private void maliopt$onLoadWorld(WorldClient world, String message, CallbackInfo ci) {
        try {
            MaliOptRuntime.onWorldChanged();
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("MinecraftMixin.loadWorld", t);
        }
    }

    @ModifyVariable(method = "displayGuiScreen", at = @At("HEAD"), argsOnly = true)
    private GuiScreen maliopt$interceptVideoSettings(GuiScreen screen) {
        try {
            if (screen instanceof GuiVideoSettings) {
                if (GuiSodiumVideoSettings.bypassCustomGui) {
                    GuiSodiumVideoSettings.bypassCustomGui = false;
                    return screen;
                }
                GuiVideoSettingsAccessor accessor = (GuiVideoSettingsAccessor) screen;
                GuiScreen parent = accessor.maliopt$getParentGuiScreen();
                GameSettings settings = accessor.maliopt$getGuiGameSettings();
                if (settings == null) {
                    settings = Minecraft.getMinecraft().gameSettings;
                }
                return new GuiSodiumVideoSettings(parent, settings);
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("MinecraftMixin.displayGuiScreen", t);
        }
        return screen;
    }
}
