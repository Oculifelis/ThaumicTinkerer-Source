package com.thaumaturgictinkerer.enchant;

import com.thaumaturgictinkerer.TTComponents;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the Thaumic Tinkerer enchantments do, after TT's ModEnchantmentHandler. */
public final class TTEnchantEvents {
    public static void register() {
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onDamage);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onUseTick);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onJump);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onFall);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(TTEnchantEvents::onBreakSpeed);
    }

    private static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) {
            return;
        }
        ItemStack held = attacker.getMainHandItem();
        float amount = event.getNewDamage();

        // Pounce: up to +125% while the attacker is in the air.
        int pounce = TTEnchants.level(attacker, TTEnchants.POUNCE);
        if (pounce > 0 && attacker.level().getBlockState(attacker.blockPosition().below()).isAir()) {
            amount *= 1 + 0.25f * pounce;
        }
        if (!held.isEmpty()) {
            // Final Strike: a level-in-19 chance of triple damage.
            int fin = TTEnchants.level(attacker, TTEnchants.FINAL_STRIKE, held);
            if (fin > 0 && fin > attacker.getRandom().nextInt(19)) {
                amount *= 3;
            }
            // Valiance: +10% a level below half health.
            int valiance = TTEnchants.level(attacker, TTEnchants.VALIANCE, held);
            if (valiance > 0 && attacker.getHealth() / attacker.getMaxHealth() < 0.5f) {
                amount *= 1 + 0.1f * valiance;
            }
            // Focused and Dispersed Strike count successive hits on the same target (at most 5).
            int focused = TTEnchants.level(attacker, TTEnchants.FOCUSED_STRIKE, held);
            int dispersed = TTEnchants.level(attacker, TTEnchants.DISPERSED_STRIKE, held);
            if (focused > 0 || dispersed > 0) {
                UUID target = event.getEntity().getUUID();
                TTComponents.Streak streak = held.get(TTComponents.STREAK.get());
                int hits = streak != null && streak.target().equals(target) ? Math.min(streak.hits() + 1, 5) : 0;
                held.set(TTComponents.STREAK.get(), new TTComponents.Streak(target, hits));
                // Focused: half damage on the first hit, building to far more on a fifth.
                if (focused > 0) {
                    amount = amount / 2 + 0.1f * hits * (amount / 2) * focused;
                }
                // Dispersed: strong opening blows that weaken the longer you stay on one target.
                if (dispersed > 0) {
                    amount *= (1 + 0.6f * dispersed) / (1 + 0.25f * dispersed + hits * 0.5f);
                }
            }
            // Vampirism: heal a heart-half per level on every hit.
            int vampirism = TTEnchants.level(attacker, TTEnchants.VAMPIRISM, held);
            if (vampirism > 0) {
                attacker.heal(vampirism);
                attacker.level().playSound(null, event.getEntity().blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.6f, 1f);
            }
        }
        event.setNewDamage(amount);
    }

    private static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        // Slow Fall: once you have fallen three blocks, brake and shave the fall distance.
        int slowFall = TTEnchants.level(player, TTEnchants.SLOW_FALL);
        Vec3 motion = player.getDeltaMovement();
        if (slowFall > 0 && !player.isShiftKeyDown() && motion.y < -0.0784 && player.fallDistance >= 2.9) {
            player.setDeltaMovement(motion.x, motion.y / (1 + slowFall * 0.33), motion.z);
            player.fallDistance = Math.max(2.9, player.fallDistance - slowFall / 3.0);
            if (player.level() instanceof ServerLevel level && player.tickCount % 3 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 1, 0.2, 0, 0.2, 0);
            }
        }
    }

    private static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        // Quick Draw: a bow draws faster, one extra tick every (6 - level) ticks.
        int quick = TTEnchants.level(event.getEntity(), TTEnchants.QUICK_DRAW, event.getItem());
        if (quick > 0 && event.getItem().getItem() instanceof BowItem && event.getDuration() % (6 - Math.min(quick, 5)) == 0) {
            event.setDuration(Math.max(2, event.getDuration() - 1));
        }
    }

    private static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        int boost = TTEnchants.level(entity, TTEnchants.ASCENT_BOOST);
        if (boost > 0 && entity instanceof Player && !entity.isShiftKeyDown()) {
            Vec3 m = entity.getDeltaMovement();
            entity.setDeltaMovement(m.x, m.y * (boost + 2) / 2.0, m.z);
        }
    }

    private static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        int shockwave = TTEnchants.level(entity, TTEnchants.SHOCKWAVE);
        if (shockwave <= 0 || event.getDistance() <= 3 || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        DamageSource source = entity instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(entity);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(10), e -> e != entity && e.isAlive())) {
            if (target.isSpectator() || entity.isAlliedTo(target) || target instanceof Merchant
                    || (target instanceof TamableAnimal tame && tame.isTame())
                    || (target instanceof Player other && (other.isCreative() || (entity instanceof ServerPlayer sp && !sp.canHarmPlayer(other))))) {
                continue;
            }
            target.hurtServer(level, source, (float) (0.1 * shockwave * event.getDistance()));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY(), entity.getZ(), 3, 1, 0, 1, 0);
    }

    private static void onBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        ItemStack held = event.getPlayer().getMainHandItem();
        if (TTEnchants.level(event.getPlayer(), TTEnchants.TUNNEL, held) > 0) {
            held.set(TTComponents.TUNNEL_YAW.get(), event.getPlayer().getYRot());
        }
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }
        BlockState state = event.getState();
        float hardness = state.getDestroySpeed(player.level(), event.getPosition().orElse(player.blockPosition()));
        // Shatter: three times a level faster on very hard blocks (obsidian and up), a little slower otherwise.
        int shatter = TTEnchants.level(player, TTEnchants.SHATTER, held);
        if (shatter > 0) {
            event.setNewSpeed(event.getNewSpeed() * (hardness > 20 ? 3 * shatter : 0.8f));
        }
        // Tunnel: faster while you keep digging the way you dug the last block, slow if you turn.
        int tunnel = TTEnchants.level(player, TTEnchants.TUNNEL, held);
        Float yaw = held.get(TTComponents.TUNNEL_YAW.get());
        if (tunnel > 0 && yaw != null) {
            event.setNewSpeed(event.getNewSpeed() * (Mth.degreesDifferenceAbs(yaw, player.getYRot()) < 50 ? 1 + 0.2f * tunnel : 0.3f));
        }
        // Disintegrate breaks soft blocks (hardness 1.5 or less) at once and nothing else; Flaming Touch does the
        // same for wood. Both wear the tool by one for each block.
        boolean disintegrate = TTEnchants.level(player, TTEnchants.DISINTEGRATE, held) > 0;
        boolean flaming = TTEnchants.level(player, TTEnchants.FLAMING_TOUCH, held) > 0;
        if ((disintegrate && hardness <= 1.5f) || (flaming && (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOODEN_SLABS) || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_FENCES)))) {
            event.setNewSpeed(Float.MAX_VALUE);
        } else if (disintegrate || flaming) {
            event.setCanceled(true);
        }
    }

    private TTEnchantEvents() {
    }
}
