package com.thaumaturgictinkerer.crops;

import com.thaumaturgictinkerer.TTKRegistry;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The four primal infusions from TT's potions. While one is on you: Aer throws whatever you hit about for a second,
 * Ignis keeps it burning for five minutes, Terra raises a 5x5 forcefield between you and it, and Aqua turns lava
 * within two blocks of you into obsidian.
 */
public final class InfusedEffects {
    public static class Infusion extends MobEffect {
        public Infusion(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    private static final Map<LivingEntity, Long> TOSSED = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> BURNING = new WeakHashMap<>();

    private InfusedEffects() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(InfusedEffects::onHit);
        NeoForge.EVENT_BUS.addListener(InfusedEffects::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(InfusedEffects::onServerTick);
    }

    private static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = event.getEntity();
        long now = level.getGameTime();
        if (player.hasEffect(TTKRegistry.EFFECT_AER)) {
            TOSSED.put(target, now);
        }
        if (player.hasEffect(TTKRegistry.EFFECT_IGNIS)) {
            BURNING.put(target, now);
        }
        if (player.hasEffect(TTKRegistry.EFFECT_TERRA)) {
            boolean alongX = Math.abs(target.getZ() - player.getZ()) < Math.abs(target.getX() - player.getX());
            int cx = Mth.floor((target.getX() + player.getX()) / 2);
            int cy = Mth.floor(player.getY() + 2);
            int cz = Mth.floor((target.getZ() + player.getZ()) / 2);
            for (int i = -2; i < 3; i++) {
                for (int j = -2; j < 3; j++) {
                    BlockPos at = alongX ? new BlockPos(cx, cy + i, cz + j) : new BlockPos(cx + j, cy + i, cz);
                    if (level.isEmptyBlock(at)) {
                        level.setBlockAndUpdate(at, TTKRegistry.FORCEFIELD.get().defaultBlockState());
                    }
                }
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || !player.hasEffect(TTKRegistry.EFFECT_AQUA)) {
            return;
        }
        BlockPos origin = player.blockPosition();
        for (BlockPos at : BlockPos.betweenClosed(origin.offset(-2, -2, -2), origin.offset(1, 1, 1))) {
            if (level.getFluidState(at).is(FluidTags.LAVA)) {
                level.setBlockAndUpdate(at, Blocks.OBSIDIAN.defaultBlockState());
                level.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        tick(TOSSED, 20, (target, level) -> {
            var random = target.getRandom();
            target.setDeltaMovement(random.nextFloat() - 0.5, random.nextFloat(), random.nextFloat() - 0.5);
            target.hurtMarked = true;
            level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(), target.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
        });
        tick(BURNING, 6000, (target, level) -> {
            target.igniteForSeconds(6);
            level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1, target.getZ(), 6, 1.2, 1.2, 1.2, 0.01);
        });
    }

    private static void tick(Map<LivingEntity, Long> map, int duration, java.util.function.BiConsumer<LivingEntity, ServerLevel> action) {
        Iterator<Map.Entry<LivingEntity, Long>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Long> entry = it.next();
            LivingEntity target = entry.getKey();
            if (!target.isAlive() || !(target.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now % 5 == 0) {
                action.accept(target, level);
            }
            if (now > entry.getValue() + duration) {
                it.remove();
            }
        }
    }
}
