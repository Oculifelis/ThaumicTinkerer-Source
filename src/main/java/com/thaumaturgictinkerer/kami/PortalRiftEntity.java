package com.thaumaturgictinkerer.kami;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Kamitesque's Portal Rift: a tear opened by a charged Reinforced Phial. Touch it to go to its dimension (or home, if
 * you are already there). Left alone it slowly eats the blocks around it. Salis Mundus used on it makes it collapse,
 * shrinking with small harmless bursts until it closes. Thaumaturge's own flux rift is a final class, so this is a
 * separate entity drawn with particles.
 */
public class PortalRiftEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PortalRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(PortalRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> COLLAPSE = SynchedEntityData.defineId(PortalRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final ResourceLocation SALIS = ResourceLocation.fromNamespaceAndPath("thaumaturge", "salis_mundus");
    public static final int START_SIZE = 10;

    public PortalRiftEntity(EntityType<? extends PortalRiftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void open(ServerLevel level, BlockPos at, DimensionHop.Kind kind) {
        PortalRiftEntity rift = new PortalRiftEntity(KamiRifts.PORTAL_RIFT.get(), level);
        rift.entityData.set(KIND, kind.ordinal());
        rift.entityData.set(SIZE, START_SIZE);
        rift.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextInt(360), 0);
        level.addFreshEntity(rift);
        level.playSound(null, at, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.5f, 1.4f);
    }

    public DimensionHop.Kind kind() {
        return DimensionHop.Kind.values()[Math.floorMod(entityData.get(KIND), DimensionHop.Kind.values().length)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(SIZE, START_SIZE);
        builder.define(COLLAPSE, false);
    }

    @Override
    public void tick() {
        super.tick();
        int size = entityData.get(SIZE);
        if (level() instanceof ServerLevel level) {
            if (entityData.get(COLLAPSE)) {
                entityData.set(SIZE, --size);
                if (random.nextInt(10) == 0) {
                    level.explode(this, getX() + random.nextGaussian() * 2, getY() + random.nextGaussian() * 2,
                            getZ() + random.nextGaussian() * 2, random.nextFloat() / 2, Level.ExplosionInteraction.NONE);
                }
                if (size <= 1) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.75, getZ(), 60, 0.5, 0.5, 0.5, 0.4);
                    discard();
                }
                return;
            }
            if (tickCount % 20 == 0) {
                eat(level);
            }
            if (tickCount % 300 == 0) {
                playSound(SoundEvents.PORTAL_AMBIENT, 0.15f, 0.75f);
            }
        } else {
            for (int i = 0; i < 2 + size / 4; i++) {
                level().addParticle(kind() == DimensionHop.Kind.NETHER ? ParticleTypes.PORTAL : ParticleTypes.REVERSE_PORTAL,
                        getX() + random.nextGaussian() * 0.3, getY() + 0.75 + random.nextGaussian() * 0.5, getZ() + random.nextGaussian() * 0.3,
                        random.nextGaussian() * 0.1, random.nextGaussian() * 0.1, random.nextGaussian() * 0.1);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.WITCH, getX(), getY() + 0.75 + random.nextGaussian() * 0.4, getZ(), 0, 0, 0);
            }
        }
    }

    /** Kamitesque traces a random segment of the rift and removes the first breakable block on it; this picks one nearby. */
    private void eat(ServerLevel level) {
        BlockPos at = BlockPos.containing(position().add(random.nextGaussian() * 1.5, 0.75 + random.nextGaussian() * 1.5, random.nextGaussian() * 1.5));
        BlockState state = level.getBlockState(at);
        if (!state.isAir() && state.getDestroySpeed(level, at) >= 0 && !state.getCollisionShape(level, at).isEmpty()) {
            level.levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(state));
            level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        }
    }

    @Override
    public void playerTouch(Player player) {
        if (!level().isClientSide() && !entityData.get(COLLAPSE)) {
            DimensionHop.travel(player, kind());
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(BuiltInRegistries.ITEM.get(SALIS)) || entityData.get(COLLAPSE)) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            entityData.set(COLLAPSE, true);
            playSound(SoundEvents.PORTAL_TRIGGER, 0.6f, 0.5f);
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag ttTag) {
        ValueOutput output = new ValueOutput(ttTag, registryAccess());
        output.putString("dimension", kind().id());
        output.putInt("size", entityData.get(SIZE));
        output.putBoolean("collapse", entityData.get(COLLAPSE));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag ttTag) {
        ValueInput input = new ValueInput(ttTag, registryAccess());
        entityData.set(KIND, input.getStringOr("dimension", "nether").equals("end") ? DimensionHop.Kind.END.ordinal() : DimensionHop.Kind.NETHER.ordinal());
        entityData.set(SIZE, input.getIntOr("size", START_SIZE));
        entityData.set(COLLAPSE, input.getBooleanOr("collapse", false));
    }
}
