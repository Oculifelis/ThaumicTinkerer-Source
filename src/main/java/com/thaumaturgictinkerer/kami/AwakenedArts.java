package com.thaumaturgictinkerer.kami;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

final class AwakenedArts {
    private static final TagKey<EntityType<?>> DRAGONS =
            TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.id("dragons"));
    private static final TagKey<EntityType<?>> ABOMINATIONS =
            TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.id("abominations"));
    enum Art {
        PICK(4), SHOVEL(4), SWORD(5), SICKLE(5);
        final int modes;
        final String key;
        Art(int modes) {
            this.modes = modes;
            this.key = name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private record Swing(LivingEntity target, int tick) {}
    private static final Map<Player, Swing> FULL_SWINGS = new WeakHashMap<>();
    static int mode(ItemStack stack) { return stack.getOrDefault(KamiGear.SPECIAL_MODE.get(), 0); }
    static Component label(ItemStack stack, Art kind) {
        return Component.translatable("tooltip.thaumaturgictinkerer.art." + kind.key + "." + mode(stack));
    }
    static InteractionResult use(Player player, InteractionHand hand, Art kind) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer) {
                stack.set(KamiGear.SPECIAL_MODE.get(), (mode(stack) + 1) % kind.modes);
                player.displayClientMessage(label(stack, kind), true);
            }
            return InteractionResult.SUCCESS;
        }
        if (kind == Art.SWORD || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    static void preview(ItemStack stack, LivingEntity user, int ticks, Art kind) {
        if (!(user instanceof ServerPlayer player) || ticks < 10 || ticks > 150 || ticks % 10 != 0) return;
        int reach = ticks / 10;
        Component message;
        if (kind == Art.PICK) {
            int width = 1 + 2 * mode(stack);
            message = Component.translatable("tooltip.thaumaturgictinkerer.tunnel_charge", width, width, reach);
        } else {
            message = Component.translatable("tooltip.thaumaturgictinkerer.radius_charge", label(stack, kind), reach);
        }
        player.displayClientMessage(message, true);
    }

    static boolean release(ItemStack stack, LivingEntity user, int ticks, Art kind) {
        if (!(user instanceof ServerPlayer player) || player.isSpectator() || player.getMainHandItem() != stack || ticks < 10) return false;
        int reach = Math.min(15, ticks / 10);
        if (kind == Art.PICK) {
            AwakenedTools.tunnel(player, 1 + 2 * Math.min(3, mode(stack)), reach);
            return true;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (kind == Art.SICKLE && mode(stack) > 0 && stack.getItem() instanceof HarvesterSickleItem sickle) {
            sickle.workField(level, player, mode(stack), reach);
            return true;
        }
        int hits = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 3, reach))) {
            if (target.distanceToSqr(player) > reach * reach || target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)
                    || (target instanceof Player other && !player.canHarmPlayer(other))) continue;
            if (kind == Art.SHOVEL) {
                if (target.getType().is(VoidbanisherClawItem.UNBANISHABLE) || target.getType().is(Tags.EntityTypes.BOSSES)) continue;
                int filter = mode(stack);
                if (filter == 0 && !target.getType().is(EntityTypeTags.UNDEAD) || filter == 1 && !(target instanceof Animal)
                        || filter == 2 && !(target instanceof Enemy)) continue;
                if (filter == 3 && (target instanceof Player || target instanceof Merchant || (target instanceof TamableAnimal tame && tame.isTame()))) continue;
                BlockPos ground = target.blockPosition().below();
                int distance = (int) Math.ceil(target.getBbHeight() + 1);
                if (!level.getBlockState(ground).isSolid() || level.isOutsideBuildHeight(ground.below(distance))) continue;
                target.teleportTo(target.getX(), target.getY() - distance, target.getZ());
            } else if (target instanceof Enemy) {
                if (target.hurt(level.damageSources().playerAttack(player), (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))) hits++;
            }
        }
        if (hits > 0) {
            float missing = player.getMaxHealth() - player.getHealth();
            float healed = Math.min(hits, missing);
            if (healed > 0) player.heal(healed);
            int surplus = hits - (int) Math.ceil(healed);
            if (surplus > 0) player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, Math.min(9, surplus / 2)));
        }
        return true;
    }

    static void swing(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) return;
        FULL_SWINGS.remove(player);
        if (player.getMainHandItem().getItem() instanceof AwakenedSwordItem
                && event.getTarget() instanceof LivingEntity target && player.getAttackStrengthScale(0.5f) >= 1f)
            FULL_SWINGS.put(player, new Swing(target, player.tickCount));
    }

    static void incoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && event.getSource().getDirectEntity() instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof AwakenedSwordItem) {
            int family = mode(player.getMainHandItem());
            Swing swing = FULL_SWINGS.remove(player);
            boolean undead = target.getType().is(EntityTypeTags.UNDEAD);
            boolean dragon = target.getType().is(DRAGONS);
            boolean eldritch = target.getType().is(ABOMINATIONS);
            boolean matches = switch (family) {
                case 1 -> !undead && !dragon && !eldritch;
                case 2 -> undead;
                case 3 -> dragon;
                case 4 -> eldritch;
                default -> false;
            };
            if (family != 0 && matches) {
                event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0f);
                if (swing != null && swing.target() == target && swing.tick() == player.tickCount)
                    event.setAmount(Math.max(event.getAmount(), target.getMaxHealth() * 0.2f));
            }
        }
        if (target instanceof Player wearer && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && IchorArmorItem.activeIn(wearer, EquipmentSlot.HEAD) && IchorArmorItem.activeIn(wearer, EquipmentSlot.CHEST)
                && IchorArmorItem.activeIn(wearer, EquipmentSlot.LEGS) && IchorArmorItem.activeIn(wearer, EquipmentSlot.FEET))
            event.setAmount(event.getAmount() * 0.2f);
    }
    private AwakenedArts() {}
}
