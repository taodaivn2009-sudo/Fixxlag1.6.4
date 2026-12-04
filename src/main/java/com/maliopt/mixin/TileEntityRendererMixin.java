package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.BtwWhitelist;
import com.maliopt.util.MaliOptRuntime;
import com.maliopt.util.OcclusionCuller;
import net.minecraft.src.TileEntity;
import net.minecraft.src.TileEntityRenderer;
import net.minecraft.src.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityRenderer.class)
public class TileEntityRendererMixin {
    @Shadow
    public World worldObj;

    @Shadow
    public double playerX;

    @Shadow
    public double playerY;

    @Shadow
    public double playerZ;

    @Inject(method = "renderTileEntity", at = @At("HEAD"), cancellable = true)
    private void maliopt$cullTileEntity(TileEntity tileEntity, float partialTicks, CallbackInfo ci) {
        try {
            if (tileEntity == null) {
                return;
            }
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.masterOptimizationEnabled) {
                return;
            }

            if (MaliOptConfig.tileEntityLimitEnabled && !BtwWhitelist.isDistanceExemptTileEntity(tileEntity)) {
                double maxDist = (double) MaliOptConfig.tileEntityRenderDistance;
                if (tileEntity.getDistanceFrom(this.playerX, this.playerY, this.playerZ) > maxDist * maxDist) {
                    ci.cancel();
                    return;
                }
            }

            if (MaliOptConfig.tileEntityOcclusionEnabled) {
                if (OcclusionCuller.isTileEntityOccluded(this.worldObj, this.playerX, this.playerY, this.playerZ, tileEntity)) {
                    ci.cancel();
                }
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("TileEntityRendererMixin.renderTileEntity", t);
        }
    }
}
