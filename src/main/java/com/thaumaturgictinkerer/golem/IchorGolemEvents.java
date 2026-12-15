package com.thaumaturgictinkerer.golem;

import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.ai.TaskGoal;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealAccess;
import com.leclowndu93150.thaumaturge.content.golem.tasks.TaskBoard;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Everything the Ichor golem's three modes do, driven from entity events. */
public final class IchorGolemEvents {
    private static final net.minecraft.resources.ResourceLocation WORK_SPEED = IchorGolems.id("ichor_work_speed");
    private static final net.minecraft.resources.ResourceLocation CHAMPION_BLADE = IchorGolems.id("champion_blade");
    private static final int MELEE_PRIORITY = 20;

    /** Golems inside a Sovereign's aura, with the game time the boost runs out. */
    private static final Map<EntityThaumaturgeGolem, Long> BOOSTED = new WeakHashMap<>();
    /** Fractional extra work ticks still owed to each sped-up golem. */
    private static final Map<EntityThaumaturgeGolem, Double> OWED = new WeakHashMap<>();
    /** The second seal's task a Paragon is working alongside its main job. */
    private static final Map<EntityThaumaturgeGolem, Task> SIDE_JOB = new WeakHashMap<>();
    private static boolean cleaving;

    private IchorGolemEvents() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onTick);
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onInteract);
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onFall);
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onLeave);
        NeoForge.EVENT_BUS.addListener(IchorGolemEvents::onJoin);
    }

    // ---- shared ----

    /** How many times faster than normal this golem works right now (Paragon and Sovereign boosts multiply). */
    public static double workMultiplier(EntityThaumaturgeGolem golem) {
        double mult = 1.0;
        IchorGolems.Tuning t = IchorGolems.tuning();
        if (IchorGolems.isIchor(golem) && IchorGolems.mode(golem) == IchorGolems.Mode.PARAGON) {
            mult *= t.paragon().workSpeed();
        }
        Long until = BOOSTED.get(golem);
        if (until != null && until >= golem.level().getGameTime()) {
            mult *= 1.0 + t.sovereign().workBonus();
        }
        return mult;
    }

    private static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityThaumaturgeGolem golem) || !(golem.level() instanceof ServerLevel level)) {
            return;
        }
        double mult = workMultiplier(golem);
        applySpeed(golem, mult);
        if (mult > 1.0) {
            extraWork(golem, mult - 1.0);
        } else {
            OWED.remove(golem);
        }
        boolean ichor = IchorGolems.isIchor(golem);
        IchorGolems.Mode mode = ichor ? IchorGolems.mode(golem) : null;
        // A side job keeps working on the 10-tick beat, but a Paragon looks for one every other tick while it has
        // a main job: seal jobs are often over within 10 ticks, so a slower look would miss most of them.
        boolean seeking = mode == IchorGolems.Mode.PARAGON && !SIDE_JOB.containsKey(golem) && golem.getTask() != null;
        if (golem.tickCount % 10 == 0 || (seeking && golem.tickCount % 2 == 0)) {
            sideJob(level, golem, mode == IchorGolems.Mode.PARAGON);
        }
        if (golem.tickCount % 20 != 0) {
            return;
        }
        champion(level, golem, mode == IchorGolems.Mode.CHAMPION);
        if (mode == IchorGolems.Mode.SOVEREIGN && !golem.isFollowingOwner()) {
            sovereign(level, golem);
        }
    }

    static void applySpeed(EntityThaumaturgeGolem golem, double mult) {
        AttributeInstance speed = golem.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier current = speed.getModifier(WORK_SPEED);
        double wanted = mult - 1.0;
        if (current != null && Math.abs(current.amount() - wanted) < 1.0E-6) {
            return;
        }
        speed.removeModifier(WORK_SPEED);
        if (wanted > 1.0E-6) {
            speed.addTransientModifier(new AttributeModifier(WORK_SPEED, wanted, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Runs the golem's active seal job extra times per tick, so a 2x golem works through its job twice as fast. */
    private static void extraWork(EntityThaumaturgeGolem golem, double extra) {
        double owed = OWED.getOrDefault(golem, 0.0) + extra;
        int runs = (int) Math.floor(owed);
        OWED.put(golem, owed - runs);
        for (int i = 0; i < runs; i++) {
            for (WrappedGoal wrapped : golem.goalSelector.getAvailableGoals()) {
                if (wrapped.isRunning() && wrapped.getGoal() instanceof TaskGoal job) {
                    job.tick();
                }
            }
        }
    }

    // ---- Paragon: a second seal at once ----

    private static void sideJob(ServerLevel level, EntityThaumaturgeGolem golem, boolean paragon) {
        Task side = SIDE_JOB.get(golem);
        if (side != null) {
            double reach = IchorGolems.tuning().paragon().sideReach() + 2.0;
            if (!paragon || side.isEnded() || side.isCompleted()
                    || side.pos() == null || side.pos().distToCenterSqr(golem.position()) > reach * reach) {
                finishSide(golem, side);
                return;
            }
            golem.swingArm();
            TaskBoard.attempt(level, side, golem);
            if (side.isCompleted()) {
                finishSide(golem, side);
            }
            return;
        }
        Task main = golem.getTask();
        if (!paragon || main == null || main.origin() == null) {
            return;
        }
        double reach = IchorGolems.tuning().paragon().sideReach();
        for (Task task : TaskBoard.of(level).openBlockTasks(golem.getUUID(), golem)) {
            if (task == main || task.origin() == null || task.origin().equals(main.origin()) || task.pos() == null
                    || task.pos().distToCenterSqr(golem.position()) > reach * reach || !golem.isWithinRestriction(task.pos())) {
                continue;
            }
            ISealEntity seal = GolemHelper.getSealEntity(level, task.origin());
            if (seal == null || !SealAccess.allows(seal, golem) || !task.canBePerformedBy(golem)) {
                continue;
            }
            task.claim();
            seal.behavior().onTaskStarted(level, seal, golem, task);
            SIDE_JOB.put(golem, task);
            return;
        }
    }

    private static void finishSide(EntityThaumaturgeGolem golem, Task side) {
        SIDE_JOB.remove(golem);
        if (side.isCompleted() && !side.isEnded()) {
            side.end();
        }
        if (side.isClaimed()) {
            side.release();
        }
    }

    /** The task a Paragon is doing for its second seal, or null. */
    public static Task sideJobOf(EntityThaumaturgeGolem golem) {
        return SIDE_JOB.get(golem);
    }

    // ---- Champion ----

    /** Marks the melee goal this mod adds, so it can be found and taken out again on a mode change. */
    static final class ChampionStrike extends MeleeAttackGoal {
        ChampionStrike(EntityThaumaturgeGolem golem) {
            super(golem, 1.2, true);
        }
    }

    private static void champion(ServerLevel level, EntityThaumaturgeGolem golem, boolean on) {
        WrappedGoal ours = null;
        boolean otherMelee = false;
        for (WrappedGoal wrapped : golem.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof ChampionStrike) {
                ours = wrapped;
            } else if (wrapped.getGoal() instanceof MeleeAttackGoal) {
                otherMelee = true;
            }
        }
        AttributeInstance attack = golem.getAttribute(Attributes.ATTACK_DAMAGE);
        if (!on) {
            if (ours != null) {
                golem.goalSelector.removeGoal(ours.getGoal());
            }
            if (attack != null) {
                attack.removeModifier(CHAMPION_BLADE);
            }
            return;
        }
        IchorGolems.Champion t = IchorGolems.tuning().champion();
        if (ours == null && !otherMelee) {
            golem.goalSelector.addGoal(MELEE_PRIORITY, new ChampionStrike(golem));
        }
        if (attack != null) {
            double bonus = Math.max(0.0, t.damage() - attack.getBaseValue());
            AttributeModifier current = attack.getModifier(CHAMPION_BLADE);
            if (current == null || Math.abs(current.amount() - bonus) > 1.0E-6) {
                attack.removeModifier(CHAMPION_BLADE);
                if (bonus > 0) {
                    attack.addTransientModifier(new AttributeModifier(CHAMPION_BLADE, bonus, AttributeModifier.Operation.ADD_VALUE));
                }
            }
        }
        guard(level, golem, t);
        boolean calm = golem.getTarget() == null && !golem.isFighting()
                && golem.tickCount - golem.getLastHurtByMobTimestamp() > t.regenDelay();
        if (calm && golem.getHealth() < golem.getMaxHealth() && t.regen() > 0) {
            golem.heal((float) t.regen());
        }
    }

    private static Vec3 guardCenter(EntityThaumaturgeGolem golem) {
        return !golem.isFollowingOwner() && golem.hasRestriction() ? Vec3.atCenterOf(golem.getRestrictCenter()) : golem.position();
    }

    /** Keeps the Champion on the nearest hostile anywhere in its guard area, and off anything that left it. */
    private static void guard(ServerLevel level, EntityThaumaturgeGolem golem, IchorGolems.Champion t) {
        Vec3 center = guardCenter(golem);
        double r = t.guardRadius();
        LivingEntity target = golem.getTarget();
        if (target != null && (!target.isAlive() || target.position().distanceToSqr(center) > (r + 4) * (r + 4))) {
            golem.setTarget(null);
            target = null;
        }
        if (target != null) {
            return;
        }
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r),
                e -> e instanceof Enemy && e.isAlive() && !e.isSpectator() && e.position().distanceToSqr(center) <= r * r)) {
            double d = e.distanceToSqr(golem);
            if (d < bestDist) {
                best = e;
                bestDist = d;
            }
        }
        if (best != null) {
            golem.setTarget(best);
        }
    }

    private static boolean isChampion(Entity e) {
        return e instanceof EntityThaumaturgeGolem g && IchorGolems.isIchor(g) && IchorGolems.mode(g) == IchorGolems.Mode.CHAMPION;
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        if (!(hurt.level() instanceof ServerLevel level)) {
            return;
        }
        DamageSource source = event.getSource();
        if (isChampion(hurt) && source.is(IchorGolems.CHAMPION_BLOCKS)) {
            event.setCanceled(true);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, hurt.getX(), hurt.getY(1.0), hurt.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
            return;
        }
        if (cleaving || !(source.getEntity() instanceof EntityThaumaturgeGolem golem) || source.getDirectEntity() != golem
                || !isChampion(golem)) {
            return;
        }
        cleave(level, golem, hurt, event.getAmount());
    }

    /** The Champion sweeps: every hostile in the arc in front of the Champion takes the same hit. */
    private static void cleave(ServerLevel level, EntityThaumaturgeGolem golem, LivingEntity first, float amount) {
        IchorGolems.Champion t = IchorGolems.tuning().champion();
        float dealt = (float) (amount * t.cleaveShare());
        if (dealt <= 0 || t.cleaveRange() <= 0) {
            return;
        }
        Vec3 look = golem.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0E-6) {
            look = first.position().subtract(golem.position()).multiply(1, 0, 1);
        }
        look = look.normalize();
        double cosHalf = Math.cos(Math.toRadians(t.cleaveArc() / 2.0));
        double range = t.cleaveRange();
        cleaving = true;
        try {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(range, 1.0, range),
                    e -> e != first && e != golem && e instanceof Enemy && e.isAlive())) {
                Vec3 to = e.position().subtract(golem.position()).multiply(1, 0, 1);
                double dist = to.length();
                if (dist > range + e.getBbWidth() / 2 || (dist > 1.0E-3 && to.normalize().dot(look) < cosHalf)) {
                    continue;
                }
                e.hurt(golem.damageSources().mobAttack(golem), dealt);
            }
        } finally {
            cleaving = false;
        }
        Vec3 at = golem.position().add(look.scale(1.2));
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, golem.getY(0.5), at.z, 1, 0, 0, 0, 0);
    }

    // ---- Sovereign ----

    private static void sovereign(ServerLevel level, EntityThaumaturgeGolem golem) {
        double r = IchorGolems.tuning().sovereign().radius();
        applyAura(golem, level.getEntitiesOfClass(EntityThaumaturgeGolem.class, golem.getBoundingBox().inflate(r),
                g -> g != golem && g.isAlive() && g.distanceToSqr(golem) <= r * r));
    }

    /** One aura pulse (every second): the crew works faster for the next two seconds and heals a little. */
    static void applyAura(EntityThaumaturgeGolem sovereign, java.util.List<EntityThaumaturgeGolem> crew) {
        IchorGolems.Sovereign t = IchorGolems.tuning().sovereign();
        long until = sovereign.level().getGameTime() + 40;
        for (EntityThaumaturgeGolem other : crew) {
            if (other == sovereign) {
                continue;
            }
            BOOSTED.put(other, until);
            if (t.heal() > 0 && other.getHealth() < other.getMaxHealth()) {
                other.heal((float) t.heal());
            }
        }
    }

    /** True while a Sovereign's aura covers this golem. */
    public static boolean isBoosted(EntityThaumaturgeGolem golem) {
        Long until = BOOSTED.get(golem);
        return until != null && until >= golem.level().getGameTime();
    }

    // ---- all modes ----

    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof EntityThaumaturgeGolem golem && IchorGolems.isIchor(golem)) {
            event.setCanceled(true);
        }
    }

    /** Owner, empty hand: cycle the mode. Owner holding an Ichor Pouch: strap it on as the Paragon's pack. */
    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof EntityThaumaturgeGolem golem)
                || !IchorGolems.isIchor(golem)) {
            return;
        }
        Player player = event.getEntity();
        if (player.isShiftKeyDown() || !golem.ownerIdentity().map(player.getUUID()::equals).orElse(false)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            if (!player.level().isClientSide()) {
                IchorGolems.Mode next = IchorGolems.mode(golem).next();
                IchorGolems.setMode(golem, next);
                player.displayClientMessage(Component.translatable("golem.mode.thaumaturgictinkerer.switched",
                        next.title().copy().withStyle(ChatFormatting.GOLD)), true);
            }
        } else if (held.getItem() instanceof IchorPouchItem) {
            if (!player.level().isClientSide()) {
                ItemStack old = golem.getData(IchorGolems.PACK);
                golem.setData(IchorGolems.PACK, held.copyWithCount(1));
                held.shrink(1);
                if (!old.isEmpty() && !player.addItem(old)) {
                    player.drop(old, false);
                }
                player.displayClientMessage(Component.translatable("golem.pack.thaumaturgictinkerer.fitted"), true);
            }
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof EntityThaumaturgeGolem golem) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Task side = SIDE_JOB.get(golem);
        if (side != null) {
            finishSide(golem, side);
        }
        Entity.RemovalReason reason = golem.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) {
            return;
        }
        if (reason == Entity.RemovalReason.DISCARDED && IchorGolems.isIchor(golem)) {
            keepMode(level, golem);
        }
        ItemStack pack = golem.getData(IchorGolems.PACK);
        if (!pack.isEmpty()) {
            golem.setData(IchorGolems.PACK, ItemStack.EMPTY);
            golem.spawnAtLocation(pack);
        }
    }

    /** A picked-up golem leaves as a fresh golem item beside it; write the mode onto that item. */
    private static void keepMode(ServerLevel level, EntityThaumaturgeGolem golem) {
        int mode = golem.getData(IchorGolems.MODE);
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, golem.getBoundingBox().inflate(1.0), e -> e.tickCount == 0)) {
            ItemStack stack = drop.getItem();
            if (stack.is(TTItems.GOLEM_PLACER.get()) && !stack.has(IchorGolems.ITEM_MODE.get())
                    && Objects.equals(stack.get(TTDataComponents.GOLEM_PROPERTIES.get()), golem.properties())) {
                ItemStack kept = stack.copy();
                kept.set(IchorGolems.ITEM_MODE.get(), mode);
                drop.setItem(kept);
                return;
            }
        }
    }

    /** A golem placed from an item that kept a mode starts in that mode. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof EntityThaumaturgeGolem golem)
                || !(event.getLevel() instanceof ServerLevel level) || !IchorGolems.isIchor(golem)) {
            return;
        }
        Player owner = golem.ownerIdentity().map(level::getPlayerByUUID).orElse(null);
        if (owner == null) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = owner.getItemInHand(hand);
            Integer kept = held.get(IchorGolems.ITEM_MODE.get());
            if (kept != null && held.is(TTItems.GOLEM_PLACER.get())
                    && Objects.equals(held.get(TTDataComponents.GOLEM_PROPERTIES.get()), golem.properties())) {
                IchorGolems.setMode(golem, IchorGolems.Mode.of(kept));
                return;
            }
        }
    }
}
