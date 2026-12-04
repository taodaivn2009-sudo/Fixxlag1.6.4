package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.MaliOptRuntime;
import net.minecraft.src.Block;
import net.minecraft.src.BlockLeavesBase;
import net.minecraft.src.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockLeavesBase.class)
public class BlockLeavesBaseMixin {
    @Shadow
    public boolean graphicsLevel;

    @Inject(method = "shouldSideBeRendered", at = @At("HEAD"), cancellable = true)
    private void maliopt$cullInteriorLeaves(IBlockAccess world, int x, int y, int z, int side,
                                            CallbackInfoReturnable<Boolean> cir) {
        try {
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.masterOptimizationEnabled || !MaliOptConfig.cullLeavesEnabled || !this.graphicsLevel || world == null) {
                return;
            }
            int neighborId = world.getBlockId(x, y, z);
            if (neighborId > 0 && neighborId < Block.blocksList.length) {
                Block neighbor = Block.blocksList[neighborId];
                if (neighbor != null && (neighbor instanceof BlockLeavesBase || neighbor.isLeafBlock(world, x, y, z))) {
                    cir.setReturnValue(Boolean.FALSE);
                }
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("BlockLeavesBaseMixin.shouldSideBeRendered", t);
        }
    }
}
