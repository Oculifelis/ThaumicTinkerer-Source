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
            com.thaumaturgictinkerer.compat.IchoriumFoundry.register(modBus);
            com.thaumaturgictinkerer.golem.IchorGolems.register(modBus);
            KamiEvents.register(modBus);
            com.thaumaturgictinkerer.kami.KamiGear.register(modBus);
            com.thaumaturgictinkerer.kami.KamiRifts.register(modBus);
            modBus.addListener(ThaumaturgicTinkerer::kamiPack);
        } else {
            LOG.info("KAMI content is off (config/{})", TTConfig.FILE);
        }
        com.thaumaturgictinkerer.enchant.TTEnchantEvents.register();
        com.thaumaturgictinkerer.item.XpTalismanItem.register();
        com.thaumaturgictinkerer.summon.BloodSwordItem.register();
        com.thaumaturgictinkerer.crops.InfusedEffects.register();
        SelfTest.register();
        LegacyIds.register(modBus);
    }

    /** KAMI recipes, research, loot, tags, data maps, foci and the Bedrock dimension live in their own built-in pack. */
    private static void kamiPack(net.neoforged.neoforge.event.AddPackFindersEvent event) {
        if (event.getPackType() == net.minecraft.server.packs.PackType.SERVER_DATA) {
            event.addPackFinders(id("resourcepacks/kami"), net.minecraft.server.packs.PackType.SERVER_DATA,
                    net.minecraft.network.chat.Component.literal("Thaumaturgic Tinkerer KAMI"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                    net.minecraft.server.packs.repository.Pack.Position.TOP);
        } else if (event.getPackType() == net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
            event.addPackFinders(id("resourcepacks/kami_assets"), net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                    net.minecraft.network.chat.Component.literal("Thaumaturgic Tinkerer KAMI"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                    net.minecraft.server.packs.repository.Pack.Position.TOP);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** Datapack registry entries (enchantments, the Bedrock dimension) keep the old namespace; see {@link LegacyIds}. */
    public static Identifier legacyId(String path) {
        return Identifier.fromNamespaceAndPath(LEGACY_MODID, path);
    }
}
