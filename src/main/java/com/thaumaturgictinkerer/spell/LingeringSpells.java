package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellContinuation;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Spells left standing in the world by Glyph and Totem. Each holds the rest of its spell and fires it at creatures
 * near a point until it runs out. They live in memory only and fade when the server stops.
 */
final class LingeringSpells {
    private static final List<Lingering> ACTIVE = new ArrayList<>();
    private static boolean hooked;

    private LingeringSpells() {
    }

    /**
     * One standing spell. {@code pulse} 0 means it fires on contact (Glyph); above 0, every {@code pulse} ticks.
     * {@code state[0]} is the game time it ends, {@code state[1]} how many triggers are left.
     */
    record Lingering(ResourceKey<Level> dimension, Vec3 at, double radius, double height, SpellContinuation rest,
            Optional<UUID> caster, int pulse, int rearm, int maxTargets, ParticleOptions particle, long[] state,
            Map<UUID, Long> cooldowns) {
    }

    static synchronized void hook() {
        if (hooked) {
            return;
        }
        hooked = true;
        NeoForge.EVENT_BUS.addListener(LingeringSpells::tick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> ACTIVE.clear());
    }

    static void add(ServerLevel level, Vec3 at, double radius, double height, SpellContinuation rest, Optional<UUID> caster,
            int duration, int pulse, int rearm, int triggers, int maxTargets, ParticleOptions particle) {
        hook();
        ACTIVE.add(new Lingering(level.dimension(), at, radius, height, rest, caster, pulse, rearm, maxTargets, particle,
                new long[] {level.getGameTime() + duration, triggers}, new HashMap<>()));
    }

    static int count() {
        return ACTIVE.size();
    }

    private static void tick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        List<Runnable> fire = new ArrayList<>();
        Iterator<Lingering> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Lingering l = it.next();
            ServerLevel level = server.getLevel(l.dimension());
            if (level == null || level.getGameTime() >= l.state()[0] || l.state()[1] <= 0 || !level.isLoaded(BlockPos.containing(l.at()))) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now % 8 == 0) {
                level.sendParticles(l.particle(), l.at().x, l.at().y + 0.1, l.at().z, 4, l.radius() * 0.5, 0.02, l.radius() * 0.5, 0.0);
            }
            if (l.pulse() > 0 && now % l.pulse() != 0) {
                continue;
            }
            AABB box = new AABB(l.at().x - l.radius(), l.at().y - 0.5, l.at().z - l.radius(), l.at().x + l.radius(),
                    l.at().y + l.height(), l.at().z + l.radius());
            List<SpellTarget> targets = new ArrayList<>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                if (targets.size() >= l.maxTargets()) {
                    break;
                }
                if (l.pulse() == 0 && (l.caster().filter(e.getUUID()::equals).isPresent()
                        || l.cooldowns().getOrDefault(e.getUUID(), 0L) > now)) {
                    continue;
                }
                l.cooldowns().put(e.getUUID(), now + l.rearm());
                Vec3 dir = e.position().subtract(l.at());
                targets.add(SpellTarget.entity(e, dir.lengthSqr() < 1.0E-4 ? new Vec3(0, -1, 0) : dir.normalize()));
            }
            if (!targets.isEmpty()) {
                l.state()[1]--;
                fire.add(() -> Spells.resume(level, l.rest(), targets));
            }
        }
        fire.forEach(Runnable::run);
    }
}
