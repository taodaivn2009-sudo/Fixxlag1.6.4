package com.maliopt.util;

import com.maliopt.config.MaliOptConfig;
import net.minecraft.src.AxisAlignedBB;
import net.minecraft.src.Entity;
import net.minecraft.src.MathHelper;
import net.minecraft.src.Minecraft;
import net.minecraft.src.TileEntity;
import net.minecraft.src.World;

import java.util.Arrays;

/**
 * Lightweight, allocation-free 3D voxel DDA occlusion culler with primitive open-addressing caches.
 * Designed specifically to minimize CPU & GC overhead on mobile ARM devices running GL4ES.
 */
public final class OcclusionCuller {
    private static final double MIN_CULL_DIST_SQ = 64.0D; // Never cull closer than 8 blocks
    private static final int MAX_DDA_STEPS = 144;
    private static final int CACHE_CAPACITY = 2048; // Power of 2
    private static final int CACHE_MASK = CACHE_CAPACITY - 1;
    private static final int MAX_CACHE_ENTRIES = 1200;

    // Primitive cache for entities: key = entityId, value = (expireTick << 1) | occludedBit
    private static final int[] ENTITY_KEYS = new int[CACHE_CAPACITY];
    private static final long[] ENTITY_VALS = new long[CACHE_CAPACITY];
    private static final byte[] ENTITY_USED = new byte[CACHE_CAPACITY];
    private static int entityCacheSize = 0;

    // Primitive cache for TileEntities: key = packed block coords, value = (expireTick << 1) | occludedBit
    private static final long[] TE_KEYS = new long[CACHE_CAPACITY];
    private static final long[] TE_VALS = new long[CACHE_CAPACITY];
    private static final byte[] TE_USED = new byte[CACHE_CAPACITY];
    private static int teCacheSize = 0;

    private static World lastWorld = null;
    private static double lastCacheCamX = Double.NaN;
    private static double lastCacheCamY = Double.NaN;
    private static double lastCacheCamZ = Double.NaN;

    private OcclusionCuller() {
    }

    public static void clearCaches() {
        Arrays.fill(ENTITY_USED, (byte) 0);
        entityCacheSize = 0;
        Arrays.fill(TE_USED, (byte) 0);
        teCacheSize = 0;
        lastWorld = null;
        lastCacheCamX = Double.NaN;
        lastCacheCamY = Double.NaN;
        lastCacheCamZ = Double.NaN;
    }

    public static void periodicMaintenance(int currentTick) {
        if (entityCacheSize > MAX_CACHE_ENTRIES) {
            Arrays.fill(ENTITY_USED, (byte) 0);
            entityCacheSize = 0;
        }
        if (teCacheSize > MAX_CACHE_ENTRIES) {
            Arrays.fill(TE_USED, (byte) 0);
            teCacheSize = 0;
        }
    }

    private static boolean canRunOcclusion(World world, double camX, double camY, double camZ) {
        if (world == null) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.gameSettings != null && mc.gameSettings.thirdPersonView != 0) {
            // In third-person view, camera is offset from player eye; skip occlusion to avoid false culling
            return false;
        }
        if (world != lastWorld) {
            clearCaches();
            lastWorld = world;
            lastCacheCamX = camX;
            lastCacheCamY = camY;
            lastCacheCamZ = camZ;
        } else {
            double dx = camX - lastCacheCamX;
            double dy = camY - lastCacheCamY;
            double dz = camZ - lastCacheCamZ;
            // Invalidate cache if camera moved > 1 block so peeking around corners is instant
            if (dx * dx + dy * dy + dz * dz > 1.0D) {
                Arrays.fill(ENTITY_USED, (byte) 0);
                entityCacheSize = 0;
                Arrays.fill(TE_USED, (byte) 0);
                teCacheSize = 0;
                lastCacheCamX = camX;
                lastCacheCamY = camY;
                lastCacheCamZ = camZ;
            }
        }
        return true;
    }

    public static boolean isEntityOccluded(World world, double camX, double camY, double camZ, Entity entity) {
        if (!canRunOcclusion(world, camX, camY, camZ) || BtwWhitelist.isProtectedEntity(entity)) {
            return false;
        }

        AxisAlignedBB box = entity.getVisualBoundingBox();
        if (box == null) {
            box = entity.boundingBox;
        }
        if (box == null) {
            return false;
        }

        double cx = (box.minX + box.maxX) * 0.5D;
        double cy = (box.minY + box.maxY) * 0.5D;
        double cz = (box.minZ + box.maxZ) * 0.5D;
        double dx = cx - camX;
        double dy = cy - camY;
        double dz = cz - camZ;
        if (dx * dx + dy * dy + dz * dz < MIN_CULL_DIST_SQ) {
            return false;
        }

        int now = MaliOptRuntime.getClientTick();
        int key = entity.entityId;
        int cached = lookupEntityCache(key, now);
        if (cached != -1) {
            return cached == 1;
        }

        boolean occluded = isBoxOccluded(world, camX, camY, camZ,
                box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        int ttl = MaliOptConfig.occlusionCacheTicks;
        storeEntityCache(key, now + ttl, occluded);
        return occluded;
    }

    public static boolean isTileEntityOccluded(World world, double camX, double camY, double camZ, TileEntity te) {
        if (!canRunOcclusion(world, camX, camY, camZ) || BtwWhitelist.isOcclusionProtectedTileEntity(te)) {
            return false;
        }

        double minX = te.xCoord;
        double minY = te.yCoord;
        double minZ = te.zCoord;
        double maxX = minX + 1.0D;
        double maxY = minY + 1.0D;
        double maxZ = minZ + 1.0D;

        double dx = (minX + 0.5D) - camX;
        double dy = (minY + 0.5D) - camY;
        double dz = (minZ + 0.5D) - camZ;
        if (dx * dx + dy * dy + dz * dz < MIN_CULL_DIST_SQ) {
            return false;
        }

        int now = MaliOptRuntime.getClientTick();
        long key = packBlockPos(te.xCoord, te.yCoord, te.zCoord);
        int cached = lookupTeCache(key, now);
        if (cached != -1) {
            return cached == 1;
        }

        boolean occluded = isBoxOccluded(world, camX, camY, camZ, minX, minY, minZ, maxX, maxY, maxZ);
        int ttl = MaliOptConfig.occlusionCacheTicks;
        storeTeCache(key, now + ttl, occluded);
        return occluded;
    }

    /**
     * Checks center + 8 AABB corners using 3D voxel DDA.
     * Returns true ONLY if ALL 9 points are blocked by opaque cubes.
     */
    private static boolean isBoxOccluded(World world, double camX, double camY, double camZ,
                                         double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        double cx = (minX + maxX) * 0.5D;
        double cy = (minY + maxY) * 0.5D;
        double cz = (minZ + maxZ) * 0.5D;

        // Test center first for fast-path early exit on visible targets
        if (!isRayOccluded(world, camX, camY, camZ, cx, cy, cz)) {
            return false;
        }

        // Slight inward inset prevents corners flush with floors/walls from clipping into adjacent solid blocks
        double x0 = (maxX - minX > 0.12D) ? (minX + 0.04D) : cx;
        double x1 = (maxX - minX > 0.12D) ? (maxX - 0.04D) : cx;
        double y0 = (maxY - minY > 0.12D) ? (minY + 0.04D) : cy;
        double y1 = (maxY - minY > 0.12D) ? (maxY - 0.04D) : cy;
        double z0 = (maxZ - minZ > 0.12D) ? (minZ + 0.04D) : cz;
        double z1 = (maxZ - minZ > 0.12D) ? (maxZ - 0.04D) : cz;

        // Test all 8 corners (top corners first since entities/TEs are most often visible over low obstacles)
        if (!isRayOccluded(world, camX, camY, camZ, x0, y1, z0)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x1, y1, z0)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x0, y1, z1)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x1, y1, z1)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x0, y0, z0)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x1, y0, z0)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x0, y0, z1)) return false;
        if (!isRayOccluded(world, camX, camY, camZ, x1, y0, z1)) return false;

        return true;
    }

    /**
     * Amanatides & Woo 3D voxel DDA traversal checking only world.isBlockOpaqueCube.
     */
    private static boolean isRayOccluded(World world, double sx, double sy, double sz,
                                         double ex, double ey, double ez) {
        int vx = MathHelper.floor_double(sx);
        int vy = MathHelper.floor_double(sy);
        int vz = MathHelper.floor_double(sz);

        int tx = MathHelper.floor_double(ex);
        int ty = MathHelper.floor_double(ey);
        int tz = MathHelper.floor_double(ez);

        if (vx == tx && vy == ty && vz == tz) {
            return false;
        }

        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;

        int stepX = dx > 0.0D ? 1 : (dx < 0.0D ? -1 : 0);
        int stepY = dy > 0.0D ? 1 : (dy < 0.0D ? -1 : 0);
        int stepZ = dz > 0.0D ? 1 : (dz < 0.0D ? -1 : 0);

        double tDeltaX = (stepX != 0) ? Math.abs(1.0D / dx) : Double.POSITIVE_INFINITY;
        double tDeltaY = (stepY != 0) ? Math.abs(1.0D / dy) : Double.POSITIVE_INFINITY;
        double tDeltaZ = (stepZ != 0) ? Math.abs(1.0D / dz) : Double.POSITIVE_INFINITY;

        double tMaxX = (stepX > 0) ? ((vx + 1.0D - sx) * tDeltaX)
                : (stepX < 0 ? ((sx - vx) * tDeltaX) : Double.POSITIVE_INFINITY);
        double tMaxY = (stepY > 0) ? ((vy + 1.0D - sy) * tDeltaY)
                : (stepY < 0 ? ((sy - vy) * tDeltaY) : Double.POSITIVE_INFINITY);
        double tMaxZ = (stepZ > 0) ? ((vz + 1.0D - sz) * tDeltaZ)
                : (stepZ < 0 ? ((sz - vz) * tDeltaZ) : Double.POSITIVE_INFINITY);

        int maxSteps = Math.abs(tx - vx) + Math.abs(ty - vy) + Math.abs(tz - vz);
        if (maxSteps > MAX_DDA_STEPS) {
            maxSteps = MAX_DDA_STEPS;
        }

        for (int step = 0; step < maxSteps; step++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    vx += stepX;
                    tMaxX += tDeltaX;
                } else {
                    vz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    vy += stepY;
                    tMaxY += tDeltaY;
                } else {
                    vz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            // Reached the target voxel without hitting any opaque cube
            if (vx == tx && vy == ty && vz == tz) {
                return false;
            }

            if (vy >= 0 && vy < 256) {
                if (!world.blockExists(vx, vy, vz)) {
                    return false;
                }
                if (world.isBlockOpaqueCube(vx, vy, vz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long packBlockPos(int x, int y, int z) {
        return (((long) (x & 0x3FFFFFF)) << 38) | (((long) (z & 0x3FFFFFF)) << 12) | ((long) (y & 0xFFF));
    }

    private static int lookupEntityCache(int key, int now) {
        int idx = (key * 0x9E3779B9) & CACHE_MASK;
        for (int i = 0; i < 8; i++) {
            int slot = (idx + i) & CACHE_MASK;
            if (ENTITY_USED[slot] == 0) {
                return -1;
            }
            if (ENTITY_KEYS[slot] == key) {
                long packed = ENTITY_VALS[slot];
                int expire = (int) (packed >>> 1);
                if (now < expire) {
                    return (int) (packed & 1L);
                }
                return -1;
            }
        }
        return -1;
    }

    private static void storeEntityCache(int key, int expireTick, boolean occluded) {
        if (entityCacheSize > MAX_CACHE_ENTRIES) {
            Arrays.fill(ENTITY_USED, (byte) 0);
            entityCacheSize = 0;
        }
        long packed = (((long) expireTick) << 1) | (occluded ? 1L : 0L);
        int idx = (key * 0x9E3779B9) & CACHE_MASK;
        for (int i = 0; i < 8; i++) {
            int slot = (idx + i) & CACHE_MASK;
            if (ENTITY_USED[slot] == 0) {
                ENTITY_USED[slot] = 1;
                ENTITY_KEYS[slot] = key;
                ENTITY_VALS[slot] = packed;
                entityCacheSize++;
                return;
            }
            if (ENTITY_KEYS[slot] == key) {
                ENTITY_VALS[slot] = packed;
                return;
            }
        }
        // Overwrite primary slot on collision burst to keep lookup O(1)
        ENTITY_KEYS[idx] = key;
        ENTITY_VALS[idx] = packed;
    }

    private static int lookupTeCache(long key, int now) {
        int idx = ((int) (key ^ (key >>> 32)) * 0x9E3779B9) & CACHE_MASK;
        for (int i = 0; i < 8; i++) {
            int slot = (idx + i) & CACHE_MASK;
            if (TE_USED[slot] == 0) {
                return -1;
            }
            if (TE_KEYS[slot] == key) {
                long packed = TE_VALS[slot];
                int expire = (int) (packed >>> 1);
                if (now < expire) {
                    return (int) (packed & 1L);
                }
                return -1;
            }
        }
        return -1;
    }

    private static void storeTeCache(long key, int expireTick, boolean occluded) {
        if (teCacheSize > MAX_CACHE_ENTRIES) {
            Arrays.fill(TE_USED, (byte) 0);
            teCacheSize = 0;
        }
        long packed = (((long) expireTick) << 1) | (occluded ? 1L : 0L);
        int idx = ((int) (key ^ (key >>> 32)) * 0x9E3779B9) & CACHE_MASK;
        for (int i = 0; i < 8; i++) {
            int slot = (idx + i) & CACHE_MASK;
            if (TE_USED[slot] == 0) {
                TE_USED[slot] = 1;
                TE_KEYS[slot] = key;
                TE_VALS[slot] = packed;
                teCacheSize++;
                return;
            }
            if (TE_KEYS[slot] == key) {
                TE_VALS[slot] = packed;
                return;
            }
        }
        TE_KEYS[idx] = key;
        TE_VALS[idx] = packed;
    }
}
