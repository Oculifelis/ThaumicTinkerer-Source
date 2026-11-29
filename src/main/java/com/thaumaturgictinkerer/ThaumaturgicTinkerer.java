package com.thaumaturgictinkerer;

import com.mojang.logging.LogUtils;
import com.thaumaturgictinkerer.kami.KamiData;
import com.thaumaturgictinkerer.kami.KamiEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Thaumic Tinkerer (GTNH 2.12.34), ported from the Thaumcraft 4 addon to Thaumaturge (NeoForge 26.1.2). */
@Mod(ThaumaturgicTinkerer.MODID)
public final class ThaumaturgicTinkerer {
    public static final String MODID = "thaumaturgictinkerer";
    /** The id this port used before 1.0 (as "Thaumic Tinkerer"). See {@link LegacyIds}. */
    public static final String LEGACY_MODID = "thaumictinkerer";
    public static final Logger LOG = LogUtils.getLogger();

    public ThaumaturgicTinkerer(IEventBus modBus) {
        KamiData.register(modBus);
        TTDataMaps.register(modBus);
        TTComponents.register(modBus);
        com.thaumaturgictinkerer.spell.TTSpellBehaviors.register(modBus);
        TTKRegistry.register(modBus);
        KamiEvents.register(modBus);
        com.thaumaturgictinkerer.kami.KamiGear.register(modBus);
        com.thaumaturgictinkerer.kami.KamiRifts.register(modBus);
        com.thaumaturgictinkerer.enchant.TTEnchantEvents.register();
        com.thaumaturgictinkerer.item.XpTalismanItem.register();
        com.thaumaturgictinkerer.summon.BloodSwordItem.register();
        com.thaumaturgictinkerer.crops.InfusedEffects.register();
        SelfTest.register();
        LegacyIds.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Datapack registry entries (enchantments, the Bedrock dimension) keep the old namespace; see {@link LegacyIds}. */
    public static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath(LEGACY_MODID, path);
    }
}
