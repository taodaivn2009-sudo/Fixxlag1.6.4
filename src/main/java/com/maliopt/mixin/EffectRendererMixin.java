package com.maliopt.mixin;

import btw.client.fx.particles.CindersFX;
import btw.client.fx.particles.SmallFlameFX;
import btw.client.fx.particles.WhiteCloudFX;
import btw.client.fx.particles.WhiteSmokeFX;
import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.EffectRenderer;
import net.minecraft.src.EntityDiggingFX;
import net.minecraft.src.EntityFX;
import net.minecraft.src.EntityFlameFX;
import net.minecraft.src.EntityRainFX;
import net.minecraft.src.EntitySmokeFX;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(EffectRenderer.class)
public class EffectRendererMixin {
    @Shadow
    private List[] fxLayers;

    @Inject(method = "addBlockDestroyEffects", at = @At("HEAD"), cancellable = true)
    private void maliopt$skipBlockDestroyEffects(int x, int y, int z, int blockId, int meta, CallbackInfo ci) {
        try {
            MaliOptConfig.ensureLoaded();
            if (MaliOptConfig.masterOptimizationEnabled && MaliOptConfig.particleLimitEnabled && MaliOptConfig.disableBlockBreakParticles) {
                ci.cancel();
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("EffectRendererMixin.addBlockDestroyEffects", t);
        }
    }

    @Inject(method = "addBlockHitEffects", at = @At("HEAD"), cancellable = true)
    private void maliopt$skipBlockHitEffects(int x, int y, int z, int side, CallbackInfo ci) {
        try {
            MaliOptConfig.ensureLoaded();
            if (MaliOptConfig.masterOptimizationEnabled && MaliOptConfig.particleLimitEnabled && MaliOptConfig.disableBlockBreakParticles) {
                ci.cancel();
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("EffectRendererMixin.addBlockHitEffects", t);
        }
    }

    @Inject(method = "addEffect", at = @At("HEAD"), cancellable = true)
    private void maliopt$filterAndCapParticles(EntityFX fx, CallbackInfo ci) {
        try {
            if (fx == null) {
                return;
            }
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.masterOptimizationEnabled || !MaliOptConfig.particleLimitEnabled) {
                return;
            }

            // Rain splash (EntitySplashFX extends EntityRainFX)
            if (MaliOptConfig.disableRainParticles && fx instanceof EntityRainFX) {
                ci.cancel();
                return;
            }
            // Block break particles
            if (MaliOptConfig.disableBlockBreakParticles && fx instanceof EntityDiggingFX) {
                ci.cancel();
                return;
            }
            // Smoke, flame, torch, and BTW campfire/cinder particles
            if (MaliOptConfig.disableSmokeFireParticles && (
                    fx instanceof EntitySmokeFX
                            || fx instanceof EntityFlameFX
                            || fx instanceof SmallFlameFX
                            || fx instanceof WhiteSmokeFX
                            || fx instanceof WhiteCloudFX
                            || fx instanceof CindersFX)) {
                ci.cancel();
                return;
            }

            if (this.fxLayers == null) {
                return;
            }

            int maxAllowed = MaliOptConfig.maxParticles;
            int total = 0;
            for (int i = 0; i < this.fxLayers.length; i++) {
                if (this.fxLayers[i] != null) {
                    total += this.fxLayers[i].size();
                }
            }

            // Evict oldest particles from the largest layer to strictly enforce maxAllowed
            while (total >= maxAllowed) {
                int largestIdx = -1;
                int largestSize = 0;
                for (int i = 0; i < this.fxLayers.length; i++) {
                    List layer = this.fxLayers[i];
                    if (layer != null && layer.size() > largestSize) {
                        largestSize = layer.size();
                        largestIdx = i;
                    }
                }
                if (largestIdx == -1 || largestSize == 0) {
                    ci.cancel();
                    return;
                }
                this.fxLayers[largestIdx].remove(0);
                total--;
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("EffectRendererMixin.addEffect", t);
        }
    }
}
