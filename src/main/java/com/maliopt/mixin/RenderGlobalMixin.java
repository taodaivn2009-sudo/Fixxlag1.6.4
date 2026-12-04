package com.maliopt.mixin;

import com.maliopt.config.MaliOptConfig;
import com.maliopt.util.MaliOptRuntime;
import com.maliopt.util.OcclusionCuller;
import net.minecraft.src.EntityLivingBase;
import net.minecraft.src.RenderGlobal;
import net.minecraft.src.RenderSorter;
import net.minecraft.src.WorldClient;
import net.minecraft.src.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(RenderGlobal.class)
public class RenderGlobalMixin {
    @Shadow
    private WorldClient theWorld;

    @Shadow
    private List worldRenderersToUpdate;

    @Inject(method = "setWorldAndLoadRenderers", at = @At("HEAD"))
    private void maliopt$onSetWorld(WorldClient world, CallbackInfo ci) {
        try {
            OcclusionCuller.clearCaches();
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("RenderGlobalMixin.setWorldAndLoadRenderers", t);
        }
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "updateRenderers", at = @At("HEAD"), cancellable = true)
    private void maliopt$budgetedChunkUpdates(EntityLivingBase viewer, boolean forceAll,
                                              CallbackInfoReturnable<Boolean> cir) {
        try {
            MaliOptConfig.ensureLoaded();
            if (!MaliOptConfig.masterOptimizationEnabled || !MaliOptConfig.chunkBudgetEnabled || MaliOptConfig.chunkUpdateBudget <= 0) {
                return;
            }
            if (this.worldRenderersToUpdate == null || this.worldRenderersToUpdate.isEmpty()) {
                cir.setReturnValue(Boolean.TRUE);
                return;
            }

            int budget = MaliOptConfig.chunkUpdateBudget;
            RenderSorter sorter = new RenderSorter(viewer);
            WorldRenderer[] selected = new WorldRenderer[budget];
            int selectedCount = 0;

            if (this.theWorld != null && this.theWorld.theProfiler != null) {
                this.theWorld.theProfiler.startSection("maliopt_chunk_budget");
            }

            int listSize = this.worldRenderersToUpdate.size();
            for (int i = 0; i < listSize; i++) {
                WorldRenderer candidate = (WorldRenderer) this.worldRenderersToUpdate.get(i);
                if (candidate == null) {
                    continue;
                }
                if (forceAll && !candidate.isInFrustum) {
                    continue;
                }

                // Avoid inserting duplicate references
                boolean duplicate = false;
                for (int k = 0; k < selectedCount; k++) {
                    if (selected[k] == candidate) {
                        duplicate = true;
                        break;
                    }
                }
                if (duplicate) {
                    continue;
                }

                // RenderSorter.doCompare(a, b) > 0 means 'a' has higher priority (in frustum / closer to viewer)
                int insertPos = selectedCount;
                for (int k = 0; k < selectedCount; k++) {
                    if (sorter.doCompare(candidate, selected[k]) > 0) {
                        insertPos = k;
                        break;
                    }
                }

                if (insertPos < budget) {
                    int limit = Math.min(selectedCount, budget - 1);
                    for (int k = limit; k > insertPos; k--) {
                        selected[k] = selected[k - 1];
                    }
                    selected[insertPos] = candidate;
                    if (selectedCount < budget) {
                        selectedCount++;
                    }
                }
            }

            // Rebuild only up to 'budget' highest-priority chunks this frame
            for (int i = 0; i < selectedCount; i++) {
                WorldRenderer wr = selected[i];
                if (wr != null) {
                    wr.updateRenderer();
                    wr.needsUpdate = false;
                }
            }

            // Compact worldRenderersToUpdate in place, removing rebuilt chunks and nulls
            int writeIdx = 0;
            for (int i = 0; i < listSize; i++) {
                WorldRenderer wr = (WorldRenderer) this.worldRenderersToUpdate.get(i);
                if (wr == null) {
                    continue;
                }
                boolean wasRebuilt = false;
                for (int k = 0; k < selectedCount; k++) {
                    if (selected[k] == wr) {
                        wasRebuilt = true;
                        break;
                    }
                }
                if (!wasRebuilt) {
                    if (writeIdx != i) {
                        this.worldRenderersToUpdate.set(writeIdx, wr);
                    }
                    writeIdx++;
                }
            }
            for (int i = listSize - 1; i >= writeIdx; i--) {
                this.worldRenderersToUpdate.remove(i);
            }

            if (this.theWorld != null && this.theWorld.theProfiler != null) {
                this.theWorld.theProfiler.endSection();
            }

            cir.setReturnValue(Boolean.valueOf(this.worldRenderersToUpdate.isEmpty()));
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("RenderGlobalMixin.updateRenderers", t);
        }
    }
}
