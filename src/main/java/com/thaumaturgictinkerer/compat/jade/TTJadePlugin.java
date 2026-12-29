package com.thaumaturgictinkerer.compat.jade;

import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTConfig;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.device.AnimationTabletBlockEntity;
import com.thaumaturgictinkerer.device.DisplayBlock;
import com.thaumaturgictinkerer.device.RepairerBlockEntity;
import com.thaumaturgictinkerer.kami.WarpGateBlock;
import com.thaumaturgictinkerer.kami.WarpGateBlockEntity;
import com.thaumaturgictinkerer.magnet.MagnetBlock;
import com.thaumaturgictinkerer.transvector.InterfaceBlockEntity;
import com.thaumaturgictinkerer.transvector.TransvectorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * TT's Waila lines (TTinkererProvider, MagnetProvider) for Jade: the Animation Tablet's tool and mode, what a
 * Transvector Interface is bound to, what a Repairer is working on, whether a Warp Gate takes travellers, and a
 * magnet's direction and targets. Jade finds this class by its annotation, so nothing here loads without Jade.
 */
@WailaPlugin(ThaumaturgicTinkerer.MODID)
public class TTJadePlugin implements IWailaPlugin {
    private static final Identifier UID = ThaumaturgicTinkerer.id("devices");

    @Override
    public void register(IWailaCommonRegistration registration) {
        if (!TTConfig.jade()) return;
        registration.registerBlockDataProvider(ServerDataProvider.INSTANCE, AnimationTabletBlockEntity.class);
        registration.registerBlockDataProvider(ServerDataProvider.INSTANCE, InterfaceBlockEntity.class);
        if (TTConfig.kami()) registration.registerBlockDataProvider(ServerDataProvider.INSTANCE, WarpGateBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (!TTConfig.jade()) return;
        registration.registerBlockComponent(TooltipProvider.INSTANCE, DisplayBlock.class);
        registration.registerBlockComponent(TooltipProvider.INSTANCE, TransvectorBlock.class);
        if (TTConfig.kami()) registration.registerBlockComponent(TooltipProvider.INSTANCE, WarpGateBlock.class);
    }

    enum ServerDataProvider implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof AnimationTabletBlockEntity
                    || accessor.getBlockEntity() instanceof InterfaceBlockEntity
                    || accessor.getBlockEntity() instanceof WarpGateBlockEntity;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be instanceof AnimationTabletBlockEntity tablet) {
                data.putBoolean("tt_right", tablet.mode().right());
                data.putBoolean("tt_redstone", tablet.mode().redstoneOnly());
            } else if (be instanceof InterfaceBlockEntity link) {
                BlockPos to = link.target();
                if (to != null && be.getLevel() != null && be.getLevel().isLoaded(to)) {
                    data.putString("tt_target", be.getLevel().getBlockState(to).getBlock().getDescriptionId());
                    data.putLong("tt_pos", to.asLong());
                }
            } else if (be instanceof WarpGateBlockEntity gate) {
                data.putBoolean("tt_locked", gate.locked());
            }
        }
    }

    enum TooltipProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockEntity be = accessor.getBlockEntity();
            CompoundTag data = accessor.getServerData();
            BlockState state = accessor.getBlockState();
            if (be instanceof AnimationTabletBlockEntity tablet) {
                ItemStack tool = tablet.held();
                tooltip.add(Component.translatable("jade.thaumaturgictinkerer.current_tool",
                        tool.isEmpty() ? Component.translatable("jade.thaumaturgictinkerer.nothing") : tool.getHoverName()));
                if (!tool.isEmpty() && data.contains("tt_right")) {
                    tooltip.add(Component.translatable(data.getBooleanOr("tt_right", false)
                            ? "jade.thaumaturgictinkerer.right_click" : "jade.thaumaturgictinkerer.left_click"));
                    tooltip.add(Component.translatable(data.getBooleanOr("tt_redstone", false)
                            ? "jade.thaumaturgictinkerer.redstone" : "jade.thaumaturgictinkerer.autonomous"));
                }
            } else if (be instanceof InterfaceBlockEntity) {
                String target = data.getStringOr("tt_target", "");
                tooltip.add(Component.translatable("jade.thaumaturgictinkerer.connected", target.isEmpty()
                        ? Component.translatable("jade.thaumaturgictinkerer.nothing") : Component.translatable(target)));
                if (!target.isEmpty()) {
                    BlockPos to = BlockPos.of(data.getLongOr("tt_pos", 0L));
                    tooltip.add(Component.literal("x: " + to.getX() + " y: " + to.getY() + " z: " + to.getZ()));
                }
            } else if (be instanceof RepairerBlockEntity repairer && !repairer.held().isEmpty()) {
                ItemStack item = repairer.held();
                tooltip.add(Component.translatable(item.isDamaged() ? "jade.thaumaturgictinkerer.repairing"
                        : "jade.thaumaturgictinkerer.finished_repairing", item.getHoverName()));
            } else if (be instanceof WarpGateBlockEntity && data.contains("tt_locked")) {
                tooltip.add(Component.translatable(data.getBooleanOr("tt_locked", false)
                        ? "jade.thaumaturgictinkerer.disallow_incoming" : "jade.thaumaturgictinkerer.allow_incoming"));
            } else if (state.getBlock() instanceof MagnetBlock) {
                boolean pushing = state.getValue(MagnetBlock.PUSH);
                tooltip.add(Component.translatable(pushing ? "jade.thaumaturgictinkerer.pushing_mode" : "jade.thaumaturgictinkerer.pulling_mode"));
                if (state.is(TTKRegistry.MOB_MAGNET.get()) && be instanceof com.thaumaturgictinkerer.device.DisplayBlockEntity magnet) {
                    String key = "jade.thaumaturgictinkerer." + (pushing ? "pushing_" : "pulling_")
                            + (state.getValue(MagnetBlock.YOUNG) ? "child" : "adult");
                    EntityType<?> type = magnet.held().get(TTComponents.SOUL_PATTERN.get());
                    tooltip.add(type == null ? Component.translatable(key) : Component.translatable(key + "_type", type.getDescription()));
                }
            }
        }
    }
}
