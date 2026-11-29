package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearch;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.capability.ResearchFlag;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import java.util.ArrayList;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Worlds made with this port before 1.0 used the mod id "thaumictinkerer". Two things keep them loading:
 * <ul>
 * <li>Every entry we register (blocks, items, block entities, entities, data components, attachments, menus, sounds...)
 * gets a registry alias from its old id, so chunks, inventories and saved data resolve to the new one.</li>
 * <li>Research and research points saved under the old namespace move to the new ids when a player logs in.</li>
 * </ul>
 * Datapack registries (enchantments, the Bedrock dimension and its worldgen) have no aliases, so those entries simply
 * keep the old namespace; see {@link ThaumaturgicTinkerer#legacyId}.
 */
public final class LegacyIds {
    private LegacyIds() {}

    static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, LegacyIds::aliasRegistry);
        NeoForge.EVENT_BUS.addListener(LegacyIds::migrateKnowledge);
    }

    private static void aliasRegistry(RegisterEvent event) {
        Registry<?> registry = event.getRegistry();
        int count = 0;
        for (ResourceLocation id : new ArrayList<>(registry.keySet())) {
            if (id.getNamespace().equals(ThaumaturgicTinkerer.MODID)) {
                registry.addAlias(ThaumaturgicTinkerer.legacyId(id.getPath()), id);
                count++;
            }
        }
        if (count > 0) {
            ThaumaturgicTinkerer.LOG.debug("Aliased {} old ids in {}", count, event.getRegistryKey().location());
        }
    }

    private static ResourceLocation renamed(ResourceLocation old) {
        return old.getNamespace().equals(ThaumaturgicTinkerer.LEGACY_MODID) ? ThaumaturgicTinkerer.id(old.getPath()) : null;
    }

    private static void migrateKnowledge(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerResearch raw = com.leclowndu93150.thaumaturge.content.research.ResearchManager.of(player);
        if (raw == null) {
            return;
        }
        IPlayerKnowledge knowledge = IPlayerKnowledge.viewOf(raw);
        int moved = migrate(raw);
        if (moved > 0) {
            knowledge.sync(player);
            ThaumaturgicTinkerer.LOG.info("Moved {} research records of {} from the old thaumictinkerer ids", moved,
                    player.getName().getString());
        }
    }

    /** Moves research, stages, flags, completion and research points from the old namespace. Returns records moved. */
    static int migrate(PlayerResearch research) {
        IPlayerKnowledge knowledge = IPlayerKnowledge.viewOf(research);
        int moved = 0;
        for (ResourceLocation old : new ArrayList<>(knowledge.knownEntries())) {
            ResourceLocation now = renamed(old);
            if (now == null) {
                continue;
            }
            knowledge.learn(now);
            int stage = knowledge.stageOf(old);
            if (stage > 0) {
                knowledge.setStage(now, Math.max(stage, knowledge.stageOf(now)));
            }
            for (ResearchFlag flag : ResearchFlag.values()) {
                if (knowledge.hasFlag(old, flag)) {
                    knowledge.addFlag(now, flag);
                }
            }
            if (knowledge.hasCompleted(old) && research instanceof PlayerKnowledge impl) {
                impl.markComplete(now);
            }
            knowledge.removeResearch(old);
            moved++;
        }
        // Research points were kept per category; the category was thaumictinkerer:thaumictinkerer.
        ResourceKey<IResearchCategory> oldCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                ResourceLocation.fromNamespaceAndPath(ThaumaturgicTinkerer.LEGACY_MODID, ThaumaturgicTinkerer.LEGACY_MODID));
        ResourceKey<IResearchCategory> newCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                ThaumaturgicTinkerer.id(ThaumaturgicTinkerer.MODID));
        for (KnowledgeType type : KnowledgeType.values()) {
            int raw = knowledge.knowledgePoints(type, oldCategory);
            if (raw > 0) {
                knowledge.addKnowledgePoints(type, newCategory, raw);
                knowledge.addKnowledgePoints(type, oldCategory, -raw);
                moved++;
            }
        }
        return moved;
    }
}
