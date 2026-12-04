package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.BtwWhitelist;
import com.maliopt.util.MaliOptRuntime;
import com.maliopt.util.OcclusionCuller;
import net.minecraft.src.Entity;
import net.minecraft.src.EntityLivingBase;
import net.minecraft.src.RenderManager;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderManager.class)
public class RenderManagerMixin {
    @Shadow
    public World worldObj;

    @Shadow
    public EntityLivingBase livingPlayer;

    @Shadow
    public double viewerPosX;

    @Shadow
    public double viewerPosY;

    @Shadow
    public double viewerPosZ;

    @Inject(method = "renderEntity", at = @At("HEAD"), cancellable = true)
    private void maliopt$cullEntity(Entity entity, float partialTicks, CallbackInfo ci) {
        try {
            if (entity == null || entity == this.livingPlayer) {
                return;
            }
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.masterOptimizationEnabled || (!MaliOptConfig.entityLimitEnabled && !MaliOptConfig.entityOcclusionEnabled)) {
                return;
            }
            if (BtwWhitelist.isProtectedEntity(entity)) {
                return;
            }

            if (MaliOptConfig.entityLimitEnabled) {
                double dx = entity.posX - this.viewerPosX;
                double dy = entity.posY - this.viewerPosY;
                double dz = entity.posZ - this.viewerPosZ;
                double maxDist = (double) MaliOptConfig.entityRenderDistance;
                if (dx * dx + dy * dy + dz * dz > maxDist * maxDist) {
                    ci.cancel();
                    return;
                }
            }

            if (MaliOptConfig.entityOcclusionEnabled) {
                if (OcclusionCuller.isEntityOccluded(this.worldObj, this.viewerPosX, this.viewerPosY, this.viewerPosZ, entity)) {
                    ci.cancel();
                }
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("RenderManagerMixin.renderEntity", t);
        }
    }
}
