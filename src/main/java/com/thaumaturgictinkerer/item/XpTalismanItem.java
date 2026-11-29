package com.thaumaturgictinkerer.item;

import com.thaumaturgictinkerer.compat.Inv;
import net.minecraft.world.InteractionResultHolder;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTCurios;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Talisman of Remembrance (TT XP_TALISMAN): while absorbing, it soaks up experience orbs you pick up (up to 1500 points)
 * instead of you. Sneak-use toggles absorbing; use with a glass bottle in your inventory pours 10 points into a
 * Bottle o' Enchanting. TC4 wore it as a bauble; here it works from anywhere in the inventory.
 */
public class XpTalismanItem extends Item {
    public static final int MAX_XP = 1500;
    public static final int BOTTLE_COST = 10;

    public XpTalismanItem(Properties properties) {
        super(properties);
    }

    public static int xp(ItemStack stack) {
        return stack.getOrDefault(TTComponents.STORED_XP.get(), 0);
    }

    public static boolean absorbing(ItemStack stack) {
        return stack.getOrDefault(TTComponents.ABSORBING.get(), false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            stack.set(TTComponents.ABSORBING.get(), !absorbing(stack));
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.3f, 0.1f);
            return InteractionResult.SUCCESS;
        }
        if (xp(stack) < BOTTLE_COST) {
            return InteractionResult.PASS;
        }
        int bottle = player.getInventory().findSlotMatchingItem(new ItemStack(Items.GLASS_BOTTLE));
        if (bottle < 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.getInventory().removeItem(bottle, 1);
            stack.set(TTComponents.STORED_XP.get(), xp(stack) - BOTTLE_COST);
            ItemStack out = new ItemStack(Items.EXPERIENCE_BOTTLE);
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.1f,
                    0.1f + level.getRandom().nextFloat() / 2);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return absorbing(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.thaumaturgictinkerer.xp_talisman.xp", xp(stack), MAX_XP).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable(xp(stack) >= MAX_XP ? "tooltip.thaumaturgictinkerer.xp_talisman.full"
                : absorbing(stack) ? "tooltip.thaumaturgictinkerer.xp_talisman.absorbing" : "tooltip.thaumaturgictinkerer.xp_talisman.idle")
                .withStyle(ChatFormatting.GRAY));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerXpEvent.PickupXp event) -> {
            Player player = event.getEntity();
            List<ItemStack> carried = new ArrayList<>(TTCurios.worn(player));
            Inv.all(player.getInventory()).forEach(carried::add);
            for (ItemStack stack : carried) {
                if (stack.getItem() instanceof XpTalismanItem && absorbing(stack) && xp(stack) < MAX_XP) {
                    stack.set(TTComponents.STORED_XP.get(), Math.min(MAX_XP, xp(stack) + event.getOrb().getValue()));
                    event.getOrb().discard();
                    event.setCanceled(true);
                    return;
                }
            }
        });
    }
}
