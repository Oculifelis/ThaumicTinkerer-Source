package com.thaumaturgictinkerer;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Feature switches, in config/thaumaturgictinkerer-common.toml. A startup config: it is read before anything registers,
 * so a group that is off registers nothing and its data pack is never added. Changes need a game restart.
 */
public final class TTConfig {
    public static final String FILE = ThaumaturgicTinkerer.MODID + "-common.toml";
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue KAMI;
    private static final ModConfigSpec.BooleanValue ICHORIUM_CASTING;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Content groups. A group that is off registers nothing: no items, blocks, research, recipes or data.",
                "Changing these needs a game restart. Worlds that already hold items from a group lose them when it is off.")
                .push("groups");
        KAMI = b.comment("KAMI: ichor, ichorium, ichorcloth armour, awakened tools, rings and amulets, the Warp Gate,",
                "the Bedrock dimension, dimension shards, phials, the KAMI foci and Ichor Golems.")
                .define("kami", true);
        ICHORIUM_CASTING = b.comment("Molten ichorium casting recipes for Tinkers' Construct, Hephaestus and Modern Foundry.",
                "Needs kami on. Only does anything when one of those mods is installed.")
                .define("ichorium_casting", true);
        b.pop();
        SPEC = b.build();
    }

    private TTConfig() {
    }

    static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.STARTUP, SPEC, FILE);
    }

    public static boolean kami() {
        return KAMI.getAsBoolean();
    }

    public static boolean ichoriumCasting() {
        return kami() && ICHORIUM_CASTING.getAsBoolean();
    }
}
