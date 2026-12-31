package com.thaumaturgictinkerer.summon;

import net.minecraft.world.InteractionResultHolder;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Blood Sword (TT BLOOD_SWORD): 10 damage and quicker feet, but every blow costs its wielder 2 health. Held up as a
 * guard it takes 3 health instead of whatever hit you. Sneak-use toggles essence harvest: creatures it kills drop
 * their mob essence (see {@code thaumaturgictinkerer:mob_aspects}) instead of their loot.
 */
public class BloodSwordItem extends SwordItem {
    private static final ThreadLocal<Boolean> SELF_HARM = ThreadLocal.withInitial(() -> false);

    public BloodSwordItem(Properties properties) {
        // gives the blade its 950 uses, repair material, enchantability and sweep attack
        super(TTKRegistry.BLOOD, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                boolean on = !stack.getOrDefault(TTComponents.ACTIVE.get(), false);
                stack.set(TTComponents.ACTIVE.get(), on);
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.blood_sword." + (on ? "harvest_on" : "harvest_off")), true);
            }
            return InteractionResult.SUCCESS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getOrDefault(TTComponents.ACTIVE.get(), false);
    }

    private static void selfHarm(LivingEntity who, float amount) {
        if (who.level() instanceof ServerLevel level) {
            SELF_HARM.set(true);
            try {
                who.hurt(level.damageSources().magic(), amount);
            } finally {
                SELF_HARM.set(false);
            }
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (SELF_HARM.get()) {
                return;
            }
            LivingEntity target = event.getEntity();
            if (target.isUsingItem() && target.getUseItem().getItem() instanceof BloodSwordItem
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && !event.getSource().is(DamageTypeTags.BYPASSES_SHIELD)) {
                event.setCanceled(true);
                selfHarm(target, 3);
                return;
            }
            if (event.getSource().getDirectEntity() instanceof LivingEntity attacker
                    && attacker.getMainHandItem().getItem() instanceof BloodSwordItem) {
                selfHarm(attacker, 2);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent event) -> {
            if (!(event.getSource().getEntity() instanceof Player player) || !(event.getEntity() instanceof Mob mob)) {
                return;
            }
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof BloodSwordItem) || !held.getOrDefault(TTComponents.ACTIVE.get(), false)) {
                return;
            }
            List<String> kinds = mob.getType().builtInRegistryHolder().getData(TTDataMaps.MOB_ASPECTS);
            if (!MobAspectItem.validKinds(kinds)) {
                return;
            }
            event.getDrops().clear();
            for (String kind : kinds) {
                Item essence = TTKRegistry.mobAspect(kind, MobAspectItem.Grade.PLAIN);
                ItemEntity drop = new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(essence));
                drop.setPickUpDelay(10);
                event.getDrops().add(drop);
            }
        });
    }
}
