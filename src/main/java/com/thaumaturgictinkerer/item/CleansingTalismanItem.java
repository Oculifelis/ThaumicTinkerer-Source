package com.thaumaturgictinkerer.item;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import com.thaumaturgictinkerer.TTComponents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;

/**
 * Cleansing Talisman (TT CLEANSING_TALISMAN): while active and anywhere in your inventory, once a second it puts you
 * out or clears one harmful effect, for one of its 100 uses. Like TT, something that comes straight back the next
 * second (a permanent effect) is cleared for free from then on. Sneak-use toggles it. TC4 wore it as a bauble.
 */
public class CleansingTalismanItem extends Item {
    private static final Map<UUID, Object> LAST = new HashMap<>();
    private static final Object FIRE = new Object();

    public CleansingTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        stack.set(TTComponents.ACTIVE.get(), !stack.getOrDefault(TTComponents.ACTIVE.get(), false));
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.3f, 0.1f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getOrDefault(TTComponents.ACTIVE.get(), false);
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level world, Entity entity, int slotId, boolean selected) {
        if (!(world instanceof ServerLevel level)) {
            return;
        }
        if (!(entity instanceof Player player) || entity.tickCount % 20 != 0 || !stack.getOrDefault(TTComponents.ACTIVE.get(), false)) {
            return;
        }
        Object removed = null;
        if (player.isOnFire()) {
            player.clearFire();
            removed = FIRE;
        } else {
            for (MobEffectInstance effect : player.getActiveEffects()) {
                Holder<MobEffect> type = effect.getEffect();
                if (effect.getDuration() >= 20 && type.value().getCategory() == MobEffectCategory.HARMFUL) {
                    player.removeEffect(type);
                    removed = type;
                    break;
                }
            }
        }
        if (removed == null) {
            LAST.remove(player.getUUID());
            return;
        }
        if (LAST.put(player.getUUID(), removed) != removed) {
            stack.hurtAndBreak(1, level, player, item -> { });
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5f, 1.4f);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(stack.getOrDefault(TTComponents.ACTIVE.get(), false)
                ? "tooltip.thaumaturgictinkerer.active" : "tooltip.thaumaturgictinkerer.inactive").withStyle(ChatFormatting.GRAY));
    }
}
