package com.thaumaturgictinkerer.magnet;

import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import java.util.List;
import java.util.Optional;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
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
    static final int FILTER_SIZE = 12;
    record Sample(ItemStack stack, Optional<TagKey<Item>> tag) {
        static final Codec<Sample> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.CODEC.fieldOf("stack").forGetter(Sample::stack),
                TagKey.codec(Registries.ITEM).optionalFieldOf("tag").forGetter(Sample::tag)
        ).apply(instance, Sample::new));

        boolean matches(ItemStack drop, boolean exact) {
            if (tag.isPresent()) return drop.is(tag.get());
            return exact ? ItemStack.isSameItemSameComponents(drop, stack) : drop.is(stack.getItem());
        }
    }

    private static final Codec<List<Sample>> SAMPLES = Sample.CODEC.listOf(0, FILTER_SIZE);
    private final java.util.ArrayList<Sample> samples = new java.util.ArrayList<>();
    private boolean deny;
    private boolean exact;
    private final boolean mobs;

    public MagnetBlockEntity(BlockPos pos, BlockState state) {
        super(state.is(TTKRegistry.MOB_MAGNET.get()) ? TTKRegistry.MOB_MAGNET_BE.get() : TTKRegistry.MAGNET_BE.get(), pos, state);
        this.mobs = state.is(TTKRegistry.MOB_MAGNET.get());
    }

    @Override
    public com.thaumaturgictinkerer.device.DeviceMenu.Kind menuKind() {
        return mobs ? com.thaumaturgictinkerer.device.DeviceMenu.Kind.MOB_MAGNET : null;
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

    boolean acceptsDrop(ItemStack stack) {
        if (samples.isEmpty()) return true;
        for (Sample sample : samples) {
            if (sample.matches(stack, exact)) {
                return !deny;
            }
        }
        return deny;
    }

    List<Sample> samples() {
        return java.util.Collections.unmodifiableList(samples);
    }

    void addSample(ItemStack stack) {
        if (stack.isEmpty() || samples.size() == FILTER_SIZE
                || samples.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s.stack(), stack))) return;
        samples.add(new Sample(stack.copyWithCount(1), Optional.empty()));
        setChanged();
    }

    void removeSample(Sample shown) {
        if (samples.remove(shown)) setChanged();
    }

    void setTag(Sample shown, Optional<TagKey<Item>> tag) {
        int index = samples.indexOf(shown);
        if (index >= 0 && (tag.isEmpty() || shown.stack().is(tag.get()))) {
            samples.set(index, new Sample(shown.stack(), tag));
            setChanged();
        }
    }

    boolean deny() { return deny; }
    boolean exact() { return exact; }

    void setDeny(boolean value) {
        deny = value;
        setChanged();
    }

    void setExact(boolean value) {
        exact = value;
        setChanged();
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider regs) {
        super.loadAdditional(tag, regs);
        var input = new com.thaumaturgictinkerer.compat.ValueInput(tag, regs);
        samples.clear();
        samples.addAll(input.read("filter_samples", SAMPLES).orElse(List.of()));
        deny = input.getBooleanOr("filter_deny", false);
        exact = input.getBooleanOr("filter_exact", false);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider regs) {
        super.saveAdditional(tag, regs);
        var output = new com.thaumaturgictinkerer.compat.ValueOutput(tag, regs);
        if (!mobs) {
            output.store("filter_samples", SAMPLES, samples);
            output.putBoolean("filter_deny", deny);
            output.putBoolean("filter_exact", exact);
        }
    }

    private boolean wants(Entity entity, boolean young) {
        if (!mobs) {
            return entity instanceof ItemEntity item && acceptsDrop(item.getItem());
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
