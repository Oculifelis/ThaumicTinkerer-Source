package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.compat.Inv;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server side of the three Kamitesque weapon infusions (component values set the ranges and cooldowns). */
public final class KamiCombat {
    /** Players whose All Fronts sweep is running, so the sweep's own hits do not sweep again. */
    private static final Set<UUID> SWEEPING = Collections.newSetFromMap(new WeakHashMap<>());

    private KamiCombat() {
    }

    /** A swing at nothing: Thousand-Yard strikes what the player looks at; Sharp Eye strikes nearby marked targets. */
    static void swingAtAir(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        KamiData.ThousandYard yard = stack.get(KamiData.THOUSAND_YARD.get());
        if (yard != null) {
            LivingEntity target = lookedAt(player, yard.range());
            if (target != null) {
                player.attack(target);
                return;
            }
        }
        KamiData.SharpEye eye = stack.get(KamiData.SHARP_EYE.get());
        if (eye != null) {
            long now = player.level().getGameTime();
            AABB box = player.getBoundingBox().inflate(eye.radius());
            for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive() && e.getData(KamiData.SHARP_EYE_MARK.get()) > now)) {
                player.attack(target);
            }
        }
    }

    private static LivingEntity lookedAt(Player player, float range) {
        Vec3 eye = player.getEyePosition();
        HitResult block = player.pick(range, 1f, false);
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(eye);
        Vec3 end = eye.add(player.getViewVector(1f).scale(reach));
        AABB box = player.getBoundingBox().expandTowards(player.getViewVector(1f).scale(reach)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.isPickable(), reach * reach);
        return hit != null ? (LivingEntity) hit.getEntity() : null;
    }

    /** Sharp Eye: a melee hit marks the target. */
    static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        KamiData.SharpEye eye = player.getMainHandItem().get(KamiData.SHARP_EYE.get());
        if (eye != null && !player.level().isClientSide() && event.getTarget() instanceof LivingEntity target) {
            target.setData(KamiData.SHARP_EYE_MARK.get(), player.level().getGameTime() + eye.markTicks());
        }
    }

    /** All Fronts: a hit that lands also strikes everything around the player. */
    static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player) {
            return;
        }
        KamiData.AllFronts fronts = player.getMainHandItem().get(KamiData.ALL_FRONTS.get());
        if (fronts == null || !SWEEPING.add(player.getUUID())) {
            return;
        }
        try {
            AABB box = player.getBoundingBox().inflate(fronts.radius(), 0, fronts.radius());
            for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e != event.getEntity() && e.isAlive() && !player.isAlliedTo(e))) {
                player.attack(other);
            }
        } finally {
            SWEEPING.remove(player.getUUID());
        }
    }

    /** All Fronts, carried anywhere in the inventory: strike the first hostile that comes close, then cool down. */
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        for (ItemStack stack : Inv.all(player.getInventory())) {
            KamiData.AllFronts fronts = stack.get(KamiData.ALL_FRONTS.get());
            if (fronts == null || player.getCooldowns().isOnCooldown(stack.getItem())) {
                continue;
            }
            AABB box = player.getBoundingBox().inflate(fronts.radius(), 0, fronts.radius());
            for (Entity e : player.level().getEntities(player, box, e -> e instanceof Enemy && e.isAlive())) {
                float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                e.hurt(player.damageSources().playerAttack(player), Math.max(damage, 1f));
                player.getCooldowns().addCooldown(stack.getItem(), fronts.guardCooldown());
                return;
            }
        }
    }
}
