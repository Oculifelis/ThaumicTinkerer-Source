package com.thaumaturgictinkerer;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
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
    private static final ModConfigSpec.BooleanValue FIRES;
    private static final ModConfigSpec.BooleanValue FLIGHT;
    private static final ModConfigSpec.BooleanValue COMPUTERCRAFT;
    private static final ModConfigSpec.BooleanValue JADE;
    private static final ModConfigSpec.BooleanValue ENDER_STORAGE;
    private static final ModConfigSpec.BooleanValue FIRE_SPREAD;
    private static final ModConfigSpec.BooleanValue CROPS_BONEMEAL;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Content groups. A group that is off registers nothing: no items, blocks, research, recipes or data.",
                "Changing these needs a game restart. Worlds that already hold items from a group lose them when it is off.",
                "A server and its players need the same settings here, or they can't join.")
                .push("groups");
        KAMI = b.comment("KAMI: ichor, ichorium, ichorcloth armour, awakened tools, rings and amulets, the Warp Gate,",
                "the Bedrock dimension, dimension shards, phials, the KAMI foci and Ichor Golems.")
                .define("kami", true);
        ICHORIUM_CASTING = b.comment("Molten Ichorium: the fluid, its bucket, and casting recipes for Tinkers' Construct, Hephaestus and Modern Foundry.",
                "Needs kami on. The recipes also need one of those mods; the fluid and bucket don't.")
                .define("ichorium_casting", true);
        FIRES = b.comment("The six imbued fires, their bottles, research and transmutation table.")
                .define("fires", true);
        FLIGHT = b.comment("Flight: the Updraft focus launch and the awakened ichorcloth robe's flight.",
                "Off, both do nothing; the items stay.")
                .define("flight", true);
        b.pop();
        b.comment("Optional mod support. Each one only loads when its mod is installed.").push("compat");
        COMPUTERCRAFT = b.comment("CC: Tweaked peripherals, the Golem Connector and the Fume Dissipator turtle upgrade.")
                .define("computercraft", true);
        JADE = b.comment("Jade tooltips for the Dynamism Tablet, magnets, Transvector Interface, Repairer and Warp Gate.")
                .define("jade", true);
        ENDER_STORAGE = b.comment("Ender Chest focus on EnderStorage chests (Minecraft 1.21.1 only).")
                .define("enderstorage", true);
        b.pop();
        b.comment("Behaviour settings.").push("settings");
        FIRE_SPREAD = b.comment("Imbued fires spread and transmute the blocks around them.")
                .define("fire_spread", true);
        CROPS_BONEMEAL = b.comment("Bone meal grows infused crops. Off by default, as in the original.")
                .define("crops_allow_bonemeal", false);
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

    public static boolean fires() {
        return FIRES.getAsBoolean();
    }

    public static boolean flight() {
        return FLIGHT.getAsBoolean();
    }

    /** CC: Tweaked is installed and its group is on. */
    public static boolean computerCraft() {
        return COMPUTERCRAFT.getAsBoolean() && ModList.get().isLoaded("computercraft");
    }

    public static boolean jade() {
        return JADE.getAsBoolean();
    }

    public static boolean enderStorage() {
        return ENDER_STORAGE.getAsBoolean() && ModList.get().isLoaded("enderstorage");
    }

    public static boolean fireSpread() {
        return FIRE_SPREAD.getAsBoolean();
    }

    public static boolean cropsAllowBonemeal() {
        return CROPS_BONEMEAL.getAsBoolean();
    }
}
