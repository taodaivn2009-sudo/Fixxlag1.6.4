package com.maliopt.util;

import api.entity.mechanical.MechanicalPowerSourceEntity;
import btw.block.tileentity.ArcaneVesselTileEntity;
import btw.block.tileentity.CampfireTileEntity;
import btw.block.tileentity.CauldronTileEntity;
import btw.block.tileentity.CrucibleTileEntity;
import btw.block.tileentity.HopperTileEntity;
import btw.block.tileentity.InfernalEnchanterTileEntity;
import btw.block.tileentity.LoomTileEntity;
import btw.block.tileentity.MillstoneTileEntity;
import btw.block.tileentity.OvenTileEntity;
import btw.block.tileentity.PulleyTileEntity;
import btw.block.tileentity.TurntableTileEntity;
import btw.block.tileentity.dispenser.BlockDispenserTileEntity;
import btw.entity.CanvasEntity;
import btw.entity.mechanical.platform.BlockLiftedByPlatformEntity;
import btw.entity.mechanical.platform.MovingAnchorEntity;
import btw.entity.mechanical.platform.MovingPlatformEntity;
import btw.entity.mechanical.source.VerticalWindMillEntity;
import btw.entity.mechanical.source.WaterWheelEntity;
import btw.entity.mechanical.source.WindMillEntity;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Entity;
import net.minecraft.src.EntityDragon;
import net.minecraft.src.EntityItemFrame;
import net.minecraft.src.EntityLightningBolt;
import net.minecraft.src.EntityPainting;
import net.minecraft.src.EntityPlayer;
import net.minecraft.src.EntityWither;
import net.minecraft.src.TileEntity;
import net.minecraft.src.TileEntityBeacon;
import net.minecraft.src.TileEntityPiston;

public final class BtwWhitelist {
    private BtwWhitelist() {
    }

    /**
     * Entities that must NEVER be distance-culled or occlusion-culled.
     * Verified directly against BTW CE 3.1.1 bytecode.
     */
    public static boolean isProtectedEntity(Entity entity) {
        if (entity == null) {
            return true;
        }
        // Never hide players, mounted/ridden entities, or entities that explicitly ignore frustum checks
        if (entity instanceof EntityPlayer) {
            return true;
        }
        if (entity.riddenByEntity != null || entity.ridingEntity != null) {
            return true;
        }
        if (entity.ignoreFrustumCheck) {
            return true;
        }
        // BTW CE 3.1.1 mechanical power sources & moving rope/pulley/platform entities
        if (entity instanceof MechanicalPowerSourceEntity
                || entity instanceof WindMillEntity
                || entity instanceof VerticalWindMillEntity
                || entity instanceof WaterWheelEntity
                || entity instanceof MovingPlatformEntity
                || entity instanceof MovingAnchorEntity
                || entity instanceof BlockLiftedByPlatformEntity
                || entity instanceof CanvasEntity) {
            return true;
        }
        // Large bosses & wall/weather entities
        if (entity instanceof EntityDragon
                || entity instanceof EntityWither
                || entity instanceof EntityPainting
                || entity instanceof EntityItemFrame
                || entity instanceof EntityLightningBolt) {
            return true;
        }
        // Oversized AABB protection (width > 2.0 or height > 3.0)
        if (entity.width > 2.0F || entity.height > 3.0F) {
            return true;
        }
        AxisAlignedBB box = entity.getVisualBoundingBox();
        if (box == null) {
            box = entity.boundingBox;
        }
        if (box != null) {
            double dx = box.maxX - box.minX;
            double dy = box.maxY - box.minY;
            double dz = box.maxZ - box.minZ;
            if (dx > 2.0D || dy > 3.0D || dz > 2.0D) {
                return true;
            }
        }
        return false;
    }

    /**
     * TileEntities exempt from distance culling (e.g., Beacons with sky beams).
     */
    public static boolean isDistanceExemptTileEntity(TileEntity te) {
        return te == null || te instanceof TileEntityBeacon;
    }

    /**
     * TileEntities exempt from occlusion culling (Beacons, Pistons, and BTW mechanical/complex devices).
     * Verified directly against BTW CE 3.1.1 bytecode.
     */
    public static boolean isOcclusionProtectedTileEntity(TileEntity te) {
        if (te == null) {
            return true;
        }
        return te instanceof TileEntityBeacon
                || te instanceof TileEntityPiston
                || te instanceof PulleyTileEntity
                || te instanceof MillstoneTileEntity
                || te instanceof TurntableTileEntity
                || te instanceof HopperTileEntity
                || te instanceof LoomTileEntity
                || te instanceof BlockDispenserTileEntity
                || te instanceof InfernalEnchanterTileEntity
                || te instanceof CampfireTileEntity
                || te instanceof CauldronTileEntity
                || te instanceof CrucibleTileEntity
                || te instanceof OvenTileEntity
                || te instanceof ArcaneVesselTileEntity;
    }
}
