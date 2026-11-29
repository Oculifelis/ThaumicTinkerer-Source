package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;

/**
 * Claw of the Voidbanisher (Kamitesque KT_ICHORIUMCLAW). One hit freezes the creature and drags it down into the
 * ground, where it is removed without drops or kill credit; the claw is used up. Players and anything tagged
 * {@code thaumaturgictinkerer:unbanishable} (bosses by default) shrug it off.
 */
public class VoidbanisherClawItem extends Item {
    public static final TagKey<EntityType<?>> UNBANISHABLE = TagKey.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.id("unbanishable"));

    public VoidbanisherClawItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(target.level() instanceof ServerLevel level) || target instanceof Player || target.getType().is(UNBANISHABLE)
                || target.hasData(KamiData.BANISHED.get())) {
            return true;
        }
        banish(level, target);
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), TTSounds.URNBREAK.get(), SoundSource.PLAYERS, 1f, 1f);
        stack.consume(1, attacker);
        return true;
    }

    static void banish(ServerLevel level, LivingEntity target) {
        target.setData(KamiData.BANISHED.get(), new KamiData.Banished(0));
        target.setInvulnerable(true);
        if (target instanceof Mob mob) {
            mob.setNoAi(true);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                10, 0.3, 0.3, 0.3, 0.02);
    }
}
