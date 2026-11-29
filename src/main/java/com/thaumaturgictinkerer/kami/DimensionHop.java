package com.thaumaturgictinkerer.kami;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Kamitesque's "gateless" travel for cut portals, rifts and unstable phials: no portal is built at the far end. The
 * Nether trip scales by 8 and looks for a standing place, as a Nether portal would; the End trip goes through the
 * vanilla End portal rules (spawn platform there, your respawn point on the way back). From the target dimension
 * itself, it takes you home to the overworld.
 */
public final class DimensionHop {
    public enum Kind {
        NETHER(Level.NETHER), END(Level.END);

        public final ResourceKey<Level> dimension;

        Kind(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private DimensionHop() {
    }

    public static void travel(Entity entity, Kind kind) {
        if (!(entity.level() instanceof ServerLevel from) || entity.isPassenger() || entity.isVehicle() || entity.isOnPortalCooldown()) {
            return;
        }
        entity.setPortalCooldown();
        DimensionTransition to;
        if (kind == Kind.END) {
            to = ((Portal) Blocks.END_PORTAL).getPortalDestination(from, entity, entity.blockPosition());
        } else {
            boolean home = from.dimension().equals(Level.NETHER);
            ServerLevel level = from.getServer().getLevel(home ? Level.OVERWORLD : Level.NETHER);
            if (level == null) {
                return;
            }
            double scale = home ? 8 : 1 / 8.0;
            int x = (int) Math.floor(entity.getX() * scale), z = (int) Math.floor(entity.getZ() * scale);
            to = new DimensionTransition(level, Vec3.atBottomCenterOf(standing(level, x, z, home)), Vec3.ZERO, entity.getYRot(),
                    entity.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }
        if (to != null) {
            from.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 1f);
            entity.changeDimension(to);
        }
    }

    /** Overworld: the surface. Nether: the highest air pocket two high over something solid, below the roof. */
    private static BlockPos standing(ServerLevel level, int x, int z, boolean overworld) {
        if (overworld) {
            return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }
        for (int y = 120; y > level.getMinBuildHeight() + 1; y--) {
            BlockPos at = new BlockPos(x, y, z);
            if (level.isEmptyBlock(at) && level.isEmptyBlock(at.above()) && level.getBlockState(at.below()).isSolid()
                    && level.getFluidState(at).isEmpty()) {
                return at;
            }
        }
        // Nothing open (Kamitesque warns of rock and lava): carve a pocket with a floor.
        BlockPos at = new BlockPos(x, 64, z);
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(at.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(at.below(), Blocks.NETHERRACK.defaultBlockState());
        return at;
    }
}
