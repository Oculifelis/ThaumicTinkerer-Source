package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.capability.ResearchFlag;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import java.util.ArrayList;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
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
        for (Identifier id : new ArrayList<>(registry.keySet())) {
            if (id.getNamespace().equals(ThaumaturgicTinkerer.MODID)) {
                registry.addAlias(ThaumaturgicTinkerer.legacyId(id.getPath()), id);
                count++;
            }
        }
        if (count > 0) {
            ThaumaturgicTinkerer.LOG.debug("Aliased {} old ids in {}", count, event.getRegistryKey().identifier());
        }
    }

    private static Identifier renamed(Identifier old) {
        return old.getNamespace().equals(ThaumaturgicTinkerer.LEGACY_MODID) ? ThaumaturgicTinkerer.id(old.getPath()) : null;
    }

    private static void migrateKnowledge(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        if (knowledge == null) {
            return;
        }
        int moved = migrate(knowledge);
        if (moved > 0) {
            knowledge.sync(player);
            ThaumaturgicTinkerer.LOG.info("Moved {} research records of {} from the old thaumictinkerer ids", moved,
                    player.getGameProfile().name());
        }
    }

    /** Moves research, stages, flags, completion and research points from the old namespace. Returns records moved. */
    static int migrate(IPlayerKnowledge knowledge) {
        int moved = 0;
        for (Identifier old : new ArrayList<>(knowledge.researchList())) {
            Identifier now = renamed(old);
            if (now == null) {
                continue;
            }
            knowledge.addResearch(now);
            int stage = knowledge.researchStage(old);
            if (stage > 0) {
                knowledge.setResearchStage(now, Math.max(stage, knowledge.researchStage(now)));
            }
            for (ResearchFlag flag : ResearchFlag.values()) {
                if (knowledge.hasResearchFlag(old, flag)) {
                    knowledge.setResearchFlag(now, flag);
                }
            }
            if (knowledge.isResearchComplete(old) && knowledge instanceof PlayerKnowledge impl) {
                impl.markComplete(now);
            }
            knowledge.removeResearch(old);
            moved++;
        }
        // Research points were kept per category; the category was thaumictinkerer:thaumictinkerer.
        ResourceKey<IResearchCategory> oldCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                Identifier.fromNamespaceAndPath(ThaumaturgicTinkerer.LEGACY_MODID, ThaumaturgicTinkerer.LEGACY_MODID));
        ResourceKey<IResearchCategory> newCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                ThaumaturgicTinkerer.id(ThaumaturgicTinkerer.MODID));
        for (KnowledgeType type : KnowledgeType.values()) {
            int raw = knowledge.rawKnowledge(type, oldCategory);
            if (raw > 0) {
                knowledge.addKnowledge(type, newCategory, raw);
                knowledge.addKnowledge(type, oldCategory, -raw);
                moved++;
            }
        }
        return moved;
    }
}
