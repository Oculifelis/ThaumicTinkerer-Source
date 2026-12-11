package com.thaumaturgictinkerer.client;

import com.mojang.logging.LogUtils;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Development-only automated check of the ichorium wand cap, inert unless the JVM runs with -Dthaumaturgictinkerer.autotest
 * (only the Gradle dev run passes it with -Pautotest, see build.gradle and tools/run_client_test.sh). It makes a fresh
 * creative superflat world "tttest", holds a greatwood wand with the ichorium cap in the main hand and a gold-capped one
 * a plain focus in the off hand, shows the cap item and an ichorium ingot on item displays, takes a first- and a third-person
 * screenshot, then looks straight down on a warp gate set in a bed of leaves at noon and at midnight, logs "TTTEST" lines and stops the client.
 */
@EventBusSubscriber(modid = ThaumaturgicTinkerer.MODID, value = Dist.CLIENT)
public final class ClientAutotest {
    private static final String MODE = System.getProperty("thaumaturgictinkerer.autotest");
    private static final Logger LOG = LogUtils.getLogger();
    private static final String WORLD = "tttest";
    /** -Pautotest=vein: survival world, cast a Vein focus at an iron ore vein, check what drops. */
    private static final boolean VEIN = "vein".equals(MODE);
    private static final long TIMEOUT_NANOS = 4L * 60L * 1_000_000_000L;

    private static boolean titleSeen;
    private static boolean creating;
    private static long titleAt;
    private static int idleTicks;
    private static int worldTicks;
    private static boolean finished;
    private static boolean movedAway;

    private ClientAutotest() {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        init();
    }

    public static void init() {
        if (MODE == null) {
            return;
        }
        LOG.info("TTTEST armed ({})", MODE);
        NeoForge.EVENT_BUS.addListener(ClientAutotest::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || finished) {
            return;
        }
        // Hidden-client rules: keep the window off-screen and never hold the mouse.
        if (!movedAway && mc.getWindow() != null) {
            org.lwjgl.glfw.GLFW.glfwSetWindowPos(mc.getWindow().getWindow(), -4000, -4000);
            movedAway = true;
        }
        if (mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
        if (titleSeen && System.nanoTime() - titleAt > TIMEOUT_NANOS) {
            LOG.info("TTTEST timeout");
            finish(mc);
            return;
        }
        try {
            step(mc);
        } catch (Throwable t) {
            LOG.error("TTTEST step failed", t);
        }
    }

    private static void step(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (!creating && mc.screen != null && !(mc.screen instanceof TitleScreen) && mc.getOverlay() == null && ++idleTicks > 200) {
                LOG.info("TTTEST dismissing {}", mc.screen.getClass().getName());
                mc.setScreen(new TitleScreen());
                idleTicks = 0;
            }
            if (!creating && mc.screen instanceof TitleScreen title && mc.getOverlay() == null) {
                creating = true;
                titleSeen = true;
                titleAt = System.nanoTime();
                LOG.info("TTTEST title");
                mc.options.pauseOnLostFocus = false;
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
                mc.options.framerateLimit().set(30);
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(5);
                deleteOldWorld(mc);
                LevelSettings settings = new LevelSettings(WORLD, VEIN ? GameType.SURVIVAL : GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new net.minecraft.world.level.GameRules(), WorldDataConfiguration.DEFAULT);
                LOG.info("TTTEST creating world {}", WORLD);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261101L, false, false), ra -> ra.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (mc.screen instanceof PauseScreen) {
            mc.setScreen(null);
        }
        worldTicks++;
        if (VEIN) {
            veinStep(mc);
            return;
        }
        if (worldTicks == 1) {
            LOG.info("TTTEST joined");
        } else if (worldTicks == 60) {
            build(mc);
        } else if (worldTicks == 300) {
            shot(mc, "first_person");
        } else if (worldTicks == 320) {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (worldTicks == 380) {
            shot(mc, "third_person");
        } else if (worldTicks == 400) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            run(mc, "item replace entity @a weapon.mainhand with minecraft:air", "item replace entity @a weapon.offhand with minecraft:air",
                    "tp @a 8.5 -58 8.5 0 90");
        } else if (worldTicks == 460) {
            shot(mc, "warp_gate_noon");
        } else if (worldTicks == 480) {
            run(mc, "time set midnight");
        } else if (worldTicks == 540) {
            shot(mc, "warp_gate_midnight");
        } else if (worldTicks == 580) {
            LOG.info("TTTEST done");
            finish(mc);
        }
    }

    /** Iron ore wall three ahead of the player (x -1..1, y -60..-58, z 3); the player looks straight at it. */
    private static void veinStep(Minecraft mc) {
        if (worldTicks == 1) {
            LOG.info("TTTEST joined (vein, survival={})", mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SURVIVAL);
        } else if (worldTicks == 60) {
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            run(mc, "time set noon", "weather clear", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
                    "gamerule doMobSpawning false", "tp @a 0.5 -60 0.5 0 0", "fill -1 -60 3 1 -58 3 minecraft:iron_ore",
                    "fill -2 -60 4 2 -57 4 minecraft:stone",
                    // a fresh survival player has not researched Vein or found the aspects; casting checks both
                    "thaumaturge research @a everything", "thaumaturge aspects @a discover all",
                    "item replace entity @a weapon.mainhand with thaumaturge:wand[thaumaturge:wand_parts={cap:\"thaumaturgictinkerer:ichorium\",rod:\"thaumaturge:greatwood\"}]");
        } else if (worldTicks == 80) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> armWand(server));
            }
        } else if (worldTicks == 120) {
            shot(mc, "vein_before");
        } else if (worldTicks == 140) {
            // a real right click on the ore: the use key, so the game runs its own block-targeted use path
            LOG.info("TTTEST vein cast, holding {}, aiming at {}", mc.player.getMainHandItem(), mc.hitResult == null ? null : mc.hitResult.getType());
            com.mojang.blaze3d.platform.InputConstants.Key use = mc.options.keyUse.getKey();
            net.minecraft.client.KeyMapping.set(use, true);
            net.minecraft.client.KeyMapping.click(use);
        } else if (worldTicks == 150) {
            LOG.info("TTTEST vein using={} remaining={}", mc.player.isUsingItem(), mc.player.getUseItemRemainingTicks());
        } else if (worldTicks == 170) {
            net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), false);
        } else if (worldTicks == 200) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> veinResult(server));
            }
        } else if (worldTicks == 210) {
            run(mc, "tp @a 0.5 -60 0.5 0 35");
        } else if (worldTicks == 260) {
            shot(mc, "vein_after");
        } else if (worldTicks == 290) {
            LOG.info("TTTEST done");
            finish(mc);
        }
    }

    /** Socket a touch + Vein focus in the held wand and fill it with vis, the way a crafted focus and a charged wand are. */
    private static void armWand(IntegratedServer server) {
        try {
            net.minecraft.server.level.ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
            net.minecraft.world.item.ItemStack wand = sp.getMainHandItem();
            var ops = server.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            var spell = com.leclowndu93150.thaumaturge.api.spell.Spell.CODEC.parse(ops, net.minecraft.nbt.TagParser.parseTag(
                    "{style:\"instant\",root:{part:\"thaumaturge:origin\",children:[{part:\"thaumaturge:touch\","
                            + "children:[{part:\"thaumaturgictinkerer:vein\"}]}]}}")).getOrThrow();
            var focus = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    net.minecraft.resources.ResourceLocation.parse("thaumaturge:focus_1")));
            focus.set(com.leclowndu93150.thaumaturge.registry.TTDataComponents.SPELL.get(), spell);
            ((com.leclowndu93150.thaumaturge.content.wands.ItemWand) wand.getItem()).socketFocus(wand, focus);
            java.util.Map<net.minecraft.resources.ResourceKey<com.leclowndu93150.thaumaturge.api.aspect.IAspect>, Integer> vis = new java.util.HashMap<>();
            for (String a : new String[] {"aer", "aqua", "ignis", "terra", "ordo", "perditio"}) {
                vis.put(net.minecraft.resources.ResourceKey.create(com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumaturge", a)), 100000);
            }
            wand.set(com.leclowndu93150.thaumaturge.registry.TTDataComponents.WAND_VIS.get(),
                    new com.leclowndu93150.thaumaturge.api.wands.WandVis(vis));
            sp.inventoryMenu.broadcastChanges();
            LOG.info("TTTEST vein wand armed: {}", wand.getComponents());
            var socketed = ((com.leclowndu93150.thaumaturge.content.wands.ItemWand) wand.getItem()).socketedFocus(wand);
            var cast = com.leclowndu93150.thaumaturge.api.spell.Spells.spellOf(socketed);
            var tier = com.leclowndu93150.thaumaturge.api.spell.Spells.tierOf(socketed).orElse(null);
            var summary = com.leclowndu93150.thaumaturge.api.spell.Spells.analyze(cast, tier, server.registryAccess(), sp);
            boolean afford = com.leclowndu93150.thaumaturge.content.wands.WandVisHelper.payCosts(wand, sp,
                    com.leclowndu93150.thaumaturge.content.spell.item.FocusItems.visSplit(summary, 1.0F, server.registryAccess()), false, false);
            LOG.info("TTTEST vein spell={} tier={} valid={} affordable={} summary={}", cast != null, tier, summary.valid(), afford, summary);
        } catch (Throwable t) {
            LOG.error("TTTEST vein arming failed", t);
        }
    }

    private static void veinResult(IntegratedServer server) {
        net.minecraft.server.level.ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
        net.minecraft.server.level.ServerLevel level = sp.serverLevel();
        int oresLeft = 0;
        for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(-1, -60, 3, 1, -58, 3)) {
            if (level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.IRON_ORE)) {
                oresLeft++;
            }
        }
        var box = new net.minecraft.world.phys.AABB(-6, -64, -4, 6, -50, 10);
        int dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream()
                .filter(e -> e.getItem().is(net.minecraft.world.item.Items.RAW_IRON)).mapToInt(e -> e.getItem().getCount()).sum();
        int carried = sp.getInventory().countItem(net.minecraft.world.item.Items.RAW_IRON);
        boolean pass = oresLeft == 0 && dropped + carried >= 9;
        LOG.info("TTTEST vein {} ores_left={} raw_iron_on_ground={} raw_iron_in_inventory={} survival={}", pass ? "PASS" : "FAIL",
                oresLeft, dropped, carried, sp.gameMode.getGameModeForPlayer());
    }

    private static void deleteOldWorld(Minecraft mc) {
        LevelStorageSource source = mc.getLevelSource();
        if (!source.levelExists(WORLD)) {
            return;
        }
        try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
            access.deleteLevel();
            LOG.info("TTTEST deleted old world {}", WORLD);
        } catch (Exception e) {
            LOG.warn("TTTEST could not delete old world {}", WORLD, e);
        }
    }

    /**
     * Superflat: grass at y=-61, the player stands at y=-60 at (0.5, 0.5) facing south; item displays three blocks ahead.
     */
    private static void build(Minecraft mc) {
        mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
        String[] commands = {
            "time set noon",
            "weather clear",
            "gamerule advance_time false",
            "gamerule advance_weather false",
            "gamerule spawn_mobs false",
            "tp @a 0.5 -60 0.5 0 15",
            "item replace entity @a weapon.mainhand with thaumaturge:wand[thaumaturge:wand_parts={cap:\"thaumaturgictinkerer:ichorium\",rod:\"thaumaturge:greatwood\"}]",
            "item replace entity @a weapon.offhand with thaumaturge:focus_1",
            "summon minecraft:item_display -0.1 -59.2 3.5 {item:{id:\"thaumaturgictinkerer:ichorium_cap\",count:1},billboard:\"vertical\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,0.8f,0.8f]}}",
            "summon minecraft:item_display 1.1 -59.2 3.5 {item:{id:\"thaumaturgictinkerer:ichorium_ingot\",count:1},billboard:\"vertical\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,0.8f,0.8f]}}",
            "fill 6 -61 6 10 -61 10 minecraft:oak_leaves[persistent=true]",
            "setblock 8 -60 8 thaumaturgictinkerer:warp_gate",
        };
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            LOG.error("TTTEST no integrated server");
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("TTTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            LOG.info("TTTEST blocks placed");
        });
    }

    private static void run(Minecraft mc, String... commands) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("TTTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
        });
    }

    private static void shot(Minecraft mc, String what) {
        String name = "tttest_" + what + "_" + (System.currentTimeMillis() / 1000) + ".png";
        File file = new File(new File(mc.gameDirectory, "screenshots"), name);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> LOG.info("TTTEST screenshot message: {}", msg.getString()));
        LOG.info("TTTEST shot {}", file.getAbsolutePath());
    }

    private static void finish(Minecraft mc) {
        finished = true;
        LOG.info("TTTEST stopping client");
        mc.stop();
    }
}
