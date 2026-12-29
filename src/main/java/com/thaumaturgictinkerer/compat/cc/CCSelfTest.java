package com.thaumaturgictinkerer.compat.cc;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.AspectAnalyzerBlockEntity;
import com.thaumaturgictinkerer.item.GasRemoverItem;
import dan200.computercraft.api.lua.LuaException;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Calls the ComputerCraft peripheral methods the way a computer would, on the server thread. */
public final class CCSelfTest {
    public interface Check {
        void check(String name, boolean ok, String detail);
    }

    private CCSelfTest() {
    }

    public static void run(ServerLevel level, BlockPos base, Check out) {
        BlockPos tabletPos = base, analyzerPos = base.east(), magnetPos = base.east(2), jarPos = base.east(3), connectorPos = base.east(4);
        try {
            level.setBlockAndUpdate(tabletPos, TTKRegistry.ANIMATION_TABLET.get().defaultBlockState());
            level.setBlockAndUpdate(analyzerPos, TTKRegistry.ASPECT_ANALYZER.get().defaultBlockState());
            level.setBlockAndUpdate(magnetPos, TTKRegistry.MAGNET.get().defaultBlockState());
            level.setBlockAndUpdate(jarPos, TTBlocks.JAR_NORMAL.get().defaultBlockState());
            level.setBlockAndUpdate(connectorPos, TTKRegistry.GOLEM_CONNECTOR.get().defaultBlockState());

            TTPeripheral tablet = TTComputerCraft.peripheral(level, tabletPos);
            out.check("cc_tablet_type", tablet != null && tablet.getType().equals("tt_animationTablet"), tablet == null ? "none" : tablet.getType());
            if (tablet != null) {
                boolean left = (Boolean) tablet.call("getLeftClick")[0];
                tablet.call("setLeftClick", false);
                boolean leftAfter = (Boolean) tablet.call("getLeftClick")[0];
                tablet.call("setRedstone", true);
                boolean redstone = (Boolean) tablet.call("getRedstone")[0];
                tablet.call("setRotation", 3.0);
                int rotation = ((Number) tablet.call("getRotation")[0]).intValue();
                boolean rejected = false;
                try {
                    tablet.call("setRotation", 9.0);
                } catch (LuaException e) {
                    rejected = e.getMessage().equals("Invalid value: 9.");
                }
                boolean trigger = (Boolean) tablet.call("trigger")[0];
                out.check("cc_tablet_methods", left && !leftAfter && redstone && rotation == 3 && rejected && !trigger,
                        "left=" + left + "->" + leftAfter + " redstone=" + redstone + " rotation=" + rotation + " rejected=" + rejected + " trigger(empty)=" + trigger);

                // TT's rotation is 0-3 on the horizontal plane; a tablet facing up has none.
                level.setBlockAndUpdate(tabletPos, level.getBlockState(tabletPos).setValue(com.thaumaturgictinkerer.device.DeviceBlock.FACING, Direction.UP));
                Object vertical = tablet.call("getRotation")[0];
                out.check("cc_tablet_vertical_rotation", vertical == null, "up=" + vertical);
            }

            if (level.getBlockEntity(analyzerPos) instanceof AspectAnalyzerBlockEntity analyzer) analyzer.setHeld(new ItemStack(Items.IRON_INGOT));
            TTPeripheral analyzer = TTComputerCraft.peripheral(level, analyzerPos);
            if (analyzer != null) {
                Object aspects = analyzer.call("getAspects")[0];
                Object counts = analyzer.call("getAspectCount")[0];
                out.check("cc_analyzer_methods", analyzer.getType().equals("tt_aspectanalyzer") && (Boolean) analyzer.call("hasItem")[0]
                        && aspects instanceof java.util.Map<?, ?> && counts instanceof java.util.Map<?, ?>, aspects + " " + counts);
            } else {
                out.check("cc_analyzer_methods", false, "no peripheral");
            }

            TTPeripheral magnet = TTComputerCraft.peripheral(level, magnetPos);
            if (magnet != null) {
                boolean pulling = (Boolean) magnet.call("isPulling")[0];
                magnet.call("setPulling", false);
                boolean after = (Boolean) magnet.call("isPulling")[0];
                Object signal = magnet.call("getSignal")[0];
                out.check("cc_magnet_methods", magnet.getType().equals("tt_magnet") && pulling && !after && signal instanceof Integer,
                        "pulling=" + pulling + "->" + after + " signal=" + signal);
                // A call that runs after the magnet was broken is refused instead of setting the magnet back.
                level.setBlockAndUpdate(magnetPos, Blocks.AIR.defaultBlockState());
                boolean refused = false;
                try {
                    magnet.call("setPulling", true);
                } catch (LuaException e) {
                    refused = true;
                }
                out.check("cc_stale_call_refused", refused && level.getBlockState(magnetPos).isAir(),
                        "refused=" + refused + " block=" + level.getBlockState(magnetPos));
                // A new magnet in the same place is a different block entity: the old peripheral must not change it.
                level.setBlockAndUpdate(magnetPos, TTKRegistry.MAGNET.get().defaultBlockState());
                BlockState placed = level.getBlockState(magnetPos);
                refused = false;
                try {
                    magnet.call("setPulling", false);
                } catch (LuaException e) {
                    refused = true;
                }
                out.check("cc_replaced_block_refused", refused && level.getBlockState(magnetPos).equals(placed),
                        "refused=" + refused + " block=" + level.getBlockState(magnetPos));
            } else {
                out.check("cc_magnet_methods", false, "no peripheral");
            }

            TTPeripheral jar = TTComputerCraft.peripheral(level, jarPos);
            boolean jarContainer = jar != null && jar.getType().equals("tt_aspectContainer");
            out.check("cc_essentia_jar", jarContainer
                            && jar.call("getAspects")[0] instanceof java.util.Map<?, ?>
                            && Integer.valueOf(0).equals(jar.call("getAspectCount", "aer")[0]),
                    jar == null ? "none" : jar.getType() + (jarContainer ? " " + Arrays.toString(jar.call("getAspects")) : ""));
            // A computer beside the jar asks from that side; TT gave it the jar's contents from every side.
            StringBuilder sides = new StringBuilder();
            boolean everySide = true;
            for (Direction side : Direction.values()) {
                Object seen = TTComputerCraft.sideProbe(level, jarPos, side);
                String type = seen instanceof TTPeripheral p ? p.getType() : seen == null ? "none" : seen.getClass().getSimpleName();
                everySide &= type.equals("tt_aspectContainer");
                sides.append(side.getName()).append('=').append(type).append(' ');
            }
            out.check("cc_essentia_jar_every_side", everySide, sides.toString().trim());

            TTPeripheral connector = TTComputerCraft.peripheral(level, connectorPos);
            out.check("cc_golem_connector", connector != null && connector.getType().equals("tt_golemconnector")
                    && connector.call("getHealth").length == 0, connector == null ? "none" : connector.getType());

            out.check("cc_turtle_upgrade_type", TTComputerCraft.FUME_DISSIPATOR.get() != null, String.valueOf(TTComputerCraft.FUME_DISSIPATOR.getId()));
            BlockPos gas = base.above(2);
            level.setBlockAndUpdate(gas, TTKRegistry.GASEOUS_LIGHT.get().defaultBlockState());
            int cleared = GasRemoverItem.clear(level, gas);
            out.check("cc_fume_dissipator_clears", cleared >= 1 && level.getBlockState(gas).isAir(), "cleared=" + cleared);
        } catch (Exception e) {
            out.check("cc_crashed", false, e.toString());
        } finally {
            for (BlockPos p : new BlockPos[] {tabletPos, analyzerPos, magnetPos, jarPos, connectorPos, base.above(2)}) {
                level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(base).inflate(8))
                    .forEach(net.minecraft.world.entity.Entity::discard);
        }
    }
}
