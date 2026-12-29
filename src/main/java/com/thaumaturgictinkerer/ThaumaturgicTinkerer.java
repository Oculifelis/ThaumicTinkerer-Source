package com.thaumaturgictinkerer;

import com.mojang.logging.LogUtils;
import com.thaumaturgictinkerer.kami.KamiData;
import com.thaumaturgictinkerer.kami.KamiEvents;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Thaumic Tinkerer (GTNH 2.12.34), ported from the Thaumcraft 4 addon to Thaumaturge (NeoForge 26.1.2). */
@Mod(ThaumaturgicTinkerer.MODID)
public final class ThaumaturgicTinkerer {
    public static final String MODID = "thaumaturgictinkerer";
    /** The id this port used before 1.0 (as "Thaumic Tinkerer"). See {@link LegacyIds}. */
    public static final String LEGACY_MODID = "thaumictinkerer";
    public static final Logger LOG = LogUtils.getLogger();

    public ThaumaturgicTinkerer(IEventBus modBus, ModContainer container) {
        TTConfig.register(container);
        TTDataMaps.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                com.thaumaturgictinkerer.crops.InfusedGrainBlock::onHarvest);
        TTComponents.register(modBus);
        com.thaumaturgictinkerer.spell.TTSpellBehaviors.register(modBus);
        TTKRegistry.register(modBus);
        if (TTConfig.kami()) {
            // KAMI content: registries, events and its data pack. With the switch off none of these classes load.
            KamiData.register(modBus);
            if (TTConfig.ichoriumCasting()) com.thaumaturgictinkerer.compat.IchoriumFoundry.register(modBus);
            com.thaumaturgictinkerer.compat.IchoriumTraits.register();
            com.thaumaturgictinkerer.golem.IchorGolems.register(modBus);
            KamiEvents.register(modBus);
            com.thaumaturgictinkerer.kami.KamiGear.register(modBus);
            com.thaumaturgictinkerer.kami.KamiRifts.register(modBus);
        } else {
            LOG.info("KAMI content is off (config/{})", TTConfig.FILE);
        }
        modBus.addListener(ThaumaturgicTinkerer::groupPacks);
        com.thaumaturgictinkerer.enchant.TTEnchantEvents.register();
        com.thaumaturgictinkerer.item.XpTalismanItem.register();
        com.thaumaturgictinkerer.summon.BloodSwordItem.register();
        com.thaumaturgictinkerer.crops.InfusedEffects.register();
        SelfTest.register();
        LegacyIds.register(modBus);
    }

    /**
     * Each content group keeps its recipes, research, loot, tags and data maps in its own built-in pack, offered only
     * while the group is on. Research that names another group's entries comes in two copies, one per state of that group,
     * so exactly one copy of every file is ever loaded.
     */
    private static void groupPacks(net.neoforged.neoforge.event.AddPackFindersEvent event) {
        if (event.getPackType() == net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
            if (TTConfig.kami()) pack(event, "kami_assets", "KAMI");
            if (TTConfig.computerCraft()) pack(event, "computercraft_assets", "ComputerCraft");
            return;
        }
        if (event.getPackType() != net.minecraft.server.packs.PackType.SERVER_DATA) return;
        pack(event, TTConfig.fires() ? "fires" : "nofires", "fires");
        if (TTConfig.kami()) {
            pack(event, "kami", "KAMI");
            pack(event, TTConfig.fires() ? "kami_fires" : "kami_nofires", "KAMI gate");
            if (TTConfig.ichoriumCasting()) pack(event, "ichorium_casting", "Molten Ichorium");
        }
        if (TTConfig.computerCraft()) pack(event, "computercraft", "ComputerCraft");
    }

    private static void pack(net.neoforged.neoforge.event.AddPackFindersEvent event, String folder, String title) {
        event.addPackFinders(id("resourcepacks/" + folder), event.getPackType(),
                net.minecraft.network.chat.Component.literal("Thaumaturgic Tinkerer " + title),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                net.minecraft.server.packs.repository.Pack.Position.TOP);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** Datapack registry entries (enchantments, the Bedrock dimension) keep the old namespace; see {@link LegacyIds}. */
    public static Identifier legacyId(String path) {
        return Identifier.fromNamespaceAndPath(LEGACY_MODID, path);
    }
}
