package com.thaumaturgictinkerer.magnet;

import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Kinetic Magnet / Mob Magnet (TT MAGNET, MOB_MAGNET). Powered by redstone, it pulls (or, with the other polarity,
 * pushes) dropped items, or creatures for the Mob Magnet, within half the signal strength in blocks. A Soul Mould
 * put into a Mob Magnet limits it to that one kind of creature; it also picks adults or young.
 */
public class MagnetBlockEntity extends DisplayBlockEntity {
    private final boolean mobs;

    public MagnetBlockEntity(BlockPos pos, BlockState state) {
        super(state.is(TTKRegistry.MOB_MAGNET.get()) ? TTKRegistry.MOB_MAGNET_BE.get() : TTKRegistry.MAGNET_BE.get(), pos, state);
        this.mobs = state.is(TTKRegistry.MOB_MAGNET.get());
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return mobs && stack.has(TTComponents.SOUL_PATTERN.get());
    }

    @Override
    public Vec3 displayOffset() {
        return new Vec3(0.5, 1.2, 0.5);
    }

    @Override
    public float displayScale() {
        return 0.4f;
    }

    private boolean wants(Entity entity, boolean young) {
        if (!mobs) {
            return entity instanceof ItemEntity;
        }
        if (!(entity instanceof LivingEntity) || entity instanceof Player) {
            return false;
        }
        if (entity instanceof AgeableMob ageable && ageable.isBaby() != young) {
            return false;
        }
        EntityType<?> pattern = held.get(TTComponents.SOUL_PATTERN.get());
        return pattern == null || entity.getType() == pattern;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MagnetBlockEntity be) {
        int signal = level.getBestNeighborSignal(pos);
        if (signal <= 0) {
            return;
        }
        boolean pull = !state.getValue(MagnetBlock.PUSH);
        boolean young = state.getValue(MagnetBlock.YOUNG);
        double range = signal / 2.0;
        Vec3 centre = Vec3.atCenterOf(pos);
        AABB box = new AABB(centre.x - range, pos.getY(), centre.z - range, centre.x + range, centre.y + range, centre.z + range);
        List<Entity> found = level.getEntities((Entity) null, box, e -> be.wants(e, young));
        for (Entity entity : found) {
            Vec3 toward = centre.subtract(entity.position());
            if (pull && toward.lengthSqr() <= 1) {
                continue;
            }
            entity.setDeltaMovement(toward.normalize().scale(pull ? 0.25 : -0.25));
            entity.hurtMarked = true;
            if (level.getGameTime() % 5 == 0 && level instanceof ServerLevel server) {
                server.sendParticles(pull ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.WAX_OFF,
                        entity.getX(), entity.getY() + 0.3, entity.getZ(), 1, 0, 0, 0, 0);
            }
        }
    }
}
