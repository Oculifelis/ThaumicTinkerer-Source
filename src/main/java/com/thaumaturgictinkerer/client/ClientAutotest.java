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
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new net.minecraft.world.level.GameRules(), WorldDataConfiguration.DEFAULT);
                LOG.info("TTTEST creating world {}", WORLD);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261101L, false, false), ra -> ra.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (mc.screen instanceof PauseScreen) {
            mc.setScreen(null);
        }
        worldTicks++;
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
