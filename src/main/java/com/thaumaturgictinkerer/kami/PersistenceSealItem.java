package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Seal of Persistence (Kamitesque KT_PERSISTENCE). Hold it in the main hand and a non-block item in the off hand,
 * then hold use for two seconds: the seal is spent and the off-hand item gets the {@code persistent} component
 * with you as its owner. Like the original, it also costs a Totem of Undying from your inventory.
 */
public class PersistenceSealItem extends Item {
    private static final int USE_TICKS = 40;

    public PersistenceSealItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        ItemStack target = player.getOffhandItem();
        if (hand != InteractionHand.MAIN_HAND || target.isEmpty() || target.getItem() instanceof BlockItem
                || target.has(KamiData.PERSISTENT.get())) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) {
            return stack;
        }
        ItemStack target = player.getOffhandItem();
        if (target.isEmpty() || target.getItem() instanceof BlockItem || target.has(KamiData.PERSISTENT.get())) {
            return stack;
        }
        if (!player.isCreative()) {
            ItemStack totem = ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().getContainerSize() && totem.isEmpty(); i++) {
                ItemStack candidate = player.getInventory().getItem(i);
                if (candidate != target && candidate.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
                    totem = candidate;
                }
            }
            if (totem.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.persistence_seal.no_totem"), true);
                return stack;
            }
            totem.shrink(1);
        }
        target.set(KamiData.PERSISTENT.get(), new KamiData.Persistent(player.getUUID(), player.getName().getString()));
        server.playSound(null, player.getX(), player.getY(), player.getZ(), TTSounds.UPGRADE.get(), SoundSource.PLAYERS, 1f, 1f);
        stack.consume(1, player);
        return stack;
    }
}
