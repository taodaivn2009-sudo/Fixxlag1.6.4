package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.Entity;
import net.minecraft.src.Render;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Render.class)
public abstract class RenderMixin {
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private void maliopt$toggleEntityShadow(Entity entity, double x, double y, double z,
                                            float shadowAlpha, float partialTicks, CallbackInfo ci) {
        try {
            MaliOptConfig.ensureLoaded();
            if (MaliOptConfig.masterOptimizationEnabled && !MaliOptConfig.entityShadowsEnabled) {
                ci.cancel();
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("RenderMixin.renderShadow", t);
        }
    }
}
