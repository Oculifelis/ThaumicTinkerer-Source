package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SpellUtil {
    private SpellUtil() {
    }

    /** Optional {@code "sound"} field shared by our behaviours: a sound event id. */
    static final Codec<Holder<SoundEvent>> SOUND = BuiltInRegistries.SOUND_EVENT.holderByNameCodec();

    /** An aspect to centivis map, as TC4 wrote focus costs. */
    static final Codec<Map<ResourceKey<IAspect>, Integer>> CENTIVIS = Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.INT);

    static void play(CastContext ctx, Optional<Holder<SoundEvent>> sound, Vec3 at, float volume, float pitch) {
        sound.ifPresent(s -> ctx.level().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch));
    }

    /** Whether the target is the caster itself: the effect sits right under the origin (or behind Self). */
    static boolean onCaster(CastContext ctx, SpellTarget target) {
        return target.entity().filter(e -> e == ctx.caster()).isPresent();
    }

    /** The block the target names, or (cast on the caster) the block the caster looks at within {@code reach}. */
    static Optional<BlockHitResult> block(CastContext ctx, SpellTarget target, double reach) {
        if (target.block().isPresent()) {
            return target.block();
        }
        if (!onCaster(ctx, target)) {
            return Optional.empty();
        }
        Vec3 from = target.position();
        BlockHitResult hit = ctx.level().clip(new ClipContext(from, from.add(target.direction().normalize().scale(reach)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, ctx.caster()));
        return hit.getType() == HitResult.Type.BLOCK ? Optional.of(hit) : Optional.empty();
    }

    /** The living creature the caster looks at within {@code reach}, if any. */
    static Optional<LivingEntity> lookedAt(CastContext ctx, SpellTarget target, double reach) {
        LivingEntity caster = ctx.caster();
        Vec3 eye = target.position();
        Vec3 look = target.direction().normalize().scale(reach);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(ctx.level(), caster, eye, eye.add(look),
                caster.getBoundingBox().expandTowards(look).inflate(1), e -> e instanceof LivingEntity living && living.isAlive(), 0F);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? Optional.of(living) : Optional.empty();
    }

    /** Where the target sits, or (cast on the caster) the point {@code reach} blocks along the look. */
    static Vec3 point(CastContext ctx, SpellTarget target, double reach) {
        return onCaster(ctx, target) ? target.position().add(target.direction().normalize().scale(reach)) : target.position();
    }

    /** The floor spot a lasting spell stands on: the face of the block reached or looked at, else where the target is. */
    static Vec3 ground(CastContext ctx, SpellTarget target, double reach) {
        return block(ctx, target, reach)
                .map(hit -> Vec3.atBottomCenterOf(hit.getBlockPos().relative(hit.getDirection())))
                .orElseGet(() -> onCaster(ctx, target) ? ctx.caster().position() : target.position());
    }

    /** Draws an extra TC4 cost from a hotbar wand; creative players pay nothing. */
    static boolean payExtra(Entity caster, Map<ResourceKey<IAspect>, Integer> centivis) {
        if (!(caster instanceof Player player) || centivis.isEmpty() || player.hasInfiniteMaterials()) {
            return true;
        }
        if (WandVisHelper.consumeSpecificFromHotbar(player, centivis, true)) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.focus.no_vis"), true);
        return false;
    }
}
