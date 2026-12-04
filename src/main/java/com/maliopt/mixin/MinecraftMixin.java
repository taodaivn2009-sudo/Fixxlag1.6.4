package com.maliopt.mixin;

import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.Minecraft;
import net.minecraft.src.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void maliopt$onClientTick(CallbackInfo ci) {
        try {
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
}
