package com.thaumaturgictinkerer.summon;

import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Summoning Altar (TT SUMMON). Every 15 seconds, unless powered, it looks for Thaumaturge pedestals on
 * its own level within five blocks holding mob essence. If three of them match a creature's
 * {@code thaumaturgictinkerer:mob_aspects} entry it summons one: plain or condensed essence is used up, a set of three
 * infused essences is kept but only works once a minute.
 */
public class SummonBlockEntity extends BlockEntity {
    public SummonBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.SUMMON_BE.get(), pos, state);
    }

    private record Essence(BlockPos pos, BlockEntityPedestal pedestal, MobAspectItem item) {
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SummonBlockEntity be) {
        long clock = level.getGameTime() + Math.floorMod(pos.hashCode(), 1200);
        if (clock % 300 != 0 || level.hasNeighborSignal(pos) || !(level instanceof ServerLevel server)) {
            return;
        }
        Map<String, List<Essence>> found = new HashMap<>();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                BlockPos at = pos.offset(dx, 0, dz);
                if (at.equals(pos)) {
                    continue;
                }
                if (level.getBlockEntity(at) instanceof BlockEntityPedestal pedestal
                        && pedestal.getItem().getItem() instanceof MobAspectItem item) {
                    found.computeIfAbsent(item.kind(), ignored -> new ArrayList<>()).add(new Essence(at, pedestal, item));
                }
            }
        }
        if (found.isEmpty()) {
            return;
        }
        for (var entry : BuiltInRegistries.ENTITY_TYPE.listElements().toList()) {
            List<String> recipe = entry.getData(TTDataMaps.MOB_ASPECTS);
            if (recipe == null) {
                continue;
            }
            List<Essence> match = match(found, recipe);
            if (match == null) {
                continue;
            }
            boolean infused = match.stream().allMatch(e -> e.item().grade() == MobAspectItem.Grade.INFUSED);
            if (infused && clock % 1200 != 0) {
                return;
            }
            if (!summon(server, pos, entry.value(), match)) {
                return;
            }
            if (!infused) {
                for (Essence e : match) {
                    ItemStack left = e.pedestal().getItem().copy();
                    left.shrink(1);
                    e.pedestal().setItem(left);
                }
            }
            return;
        }
    }

    /** Three different pedestals whose kinds are exactly the recipe's (as a multiset). */
    private static @Nullable List<Essence> match(Map<String, List<Essence>> found, List<String> recipe) {
        if (recipe.size() != 3) {
            return null;
        }
        List<Essence> result = new ArrayList<>(3);
        for (int i = 0; i < recipe.size(); i++) {
            String kind = recipe.get(i);
            int used = Collections.frequency(recipe.subList(0, i), kind);
            List<Essence> available = found.get(kind);
            if (available == null || available.size() <= used) {
                return null;
            }
            result.add(available.get(used));
        }
        return result;
    }

    private static boolean summon(ServerLevel level, BlockPos pos, EntityType<?> type, List<Essence> from) {
        var mob = type.spawn(level, pos.above(), EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) {
            return false;
        }
        for (Essence e : from) {
            double x = e.pos().getX() + 0.5, y = e.pos().getY() + 1, z = e.pos().getZ() + 0.5;
            level.sendParticles(ParticleTypes.WITCH, x, y, z, 8, 0.2, 0.2, 0.2, 0.02);
        }
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 20, 0.4, 0.5, 0.4, 0.02);
        return true;
    }
}
