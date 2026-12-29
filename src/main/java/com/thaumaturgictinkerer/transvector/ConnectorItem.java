package com.thaumaturgictinkerer.transvector;

import com.thaumaturgictinkerer.TTComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Transvector Connector (TT ItemConnector). Use it on any block to remember that block; then use it on a Transvector,
 * relay or mobilizer to bind that device to the remembered block. Sneak-use always just remembers.
 */
public class ConnectorItem extends Item {
    public ConnectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        GlobalPos stored = stack.get(TTComponents.LINK.get());
        boolean sneaking = player != null && player.isSecondaryUseActive();
        if (!sneaking && stored != null && stored.dimension() == level.dimension() && !stored.pos().equals(pos)
                && level.getBlockEntity(pos) instanceof Linkable linkable) {
            Component result = linkable.link(stored.pos());
            say(player, result != null ? result : Component.translatable("message.thaumaturgictinkerer.connector.too_far"));
            if (result != null) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
            }
            return InteractionResult.SUCCESS;
        }
        stack.set(TTComponents.LINK.get(), GlobalPos.of(level.dimension(), pos.immutable()));
        say(player, Component.translatable("message.thaumaturgictinkerer.connector.bound", pos.getX(), pos.getY(), pos.getZ()));
        return InteractionResult.SUCCESS;
    }

    /**
     * Sneak-use on a golem: ties the Golem Connector this connector remembers to that golem (TT ItemConnector with
     * ComputerCraft). True when the use was meant for a Golem Connector and is handled.
     */
    public static boolean bindGolem(Player player, ItemStack stack, net.minecraft.world.entity.Entity target) {
        if (!(target instanceof com.leclowndu93150.thaumaturge.api.golems.IGolemAPI) || !player.isSecondaryUseActive()) return false;
        GlobalPos stored = stack.get(TTComponents.LINK.get());
        Level level = player.level();
        if (stored == null || stored.dimension() != level.dimension()) {
            say(player, Component.translatable("message.thaumaturgictinkerer.golem_connector.not_linked"));
            return true;
        }
        if (!level.isLoaded(stored.pos()) || !(level.getBlockEntity(stored.pos()) instanceof com.thaumaturgictinkerer.device.GolemConnectorBlockEntity connector)) {
            say(player, Component.translatable("message.thaumaturgictinkerer.golem_connector.not_linked"));
            return true;
        }
        if (!connector.bind(target)) {
            say(player, Component.translatable("message.thaumaturgictinkerer.connector.too_far"));
            return true;
        }
        stack.remove(TTComponents.LINK.get());
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
        say(player, Component.translatable("message.thaumaturgictinkerer.golem_connector.complete"));
        return true;
    }

    private static void say(Player player, Component message) {
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }
}
