package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Awakened Ichorium Sword (TT ItemIchoriumSwordAdv): its attributes raise max absorption so the soul hearts fit. */
public class AwakenedSwordItem extends SwordItem implements AwakenedTools.Awakened {
    public AwakenedSwordItem(Properties properties) {
        super(com.thaumaturgictinkerer.TTKRegistry.ICHORIUM, properties);
    }

    @Override
    public AwakenedTools.Kind kind() {
        return AwakenedTools.Kind.SWORD;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return new net.minecraft.world.InteractionResultHolder<>(AwakenedArts.use(player, hand, AwakenedArts.Art.SWORD), player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) return super.useOn(context);
        if (context.getLevel() instanceof net.minecraft.server.level.ServerLevel) AwakenedTools.cycle(context.getPlayer(), context.getItemInHand(), kind());
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        AwakenedTools.mined(stack, level, state, pos, miner, kind());
        return super.mineBlock(stack, level, state, pos, miner);
    }

    public static final float SOUL_HEARTS_MAX = 20f;
    private static final ThreadLocal<Boolean> SWEEPING = ThreadLocal.withInitial(() -> false);

    /** Mode 1 strikes every creature of the same kind within three blocks; mode 2 grants a soul heart per hit, up to ten. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (!(attacker.level() instanceof net.minecraft.server.level.ServerLevel level) || !(attacker instanceof Player player)) {
            return true;
        }
        int mode = AwakenedTools.mode(stack);
        if (mode == 1 && !SWEEPING.get()) {
            SWEEPING.set(true);
            try {
                for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3),
                        e -> e != target && e != attacker && e.getType() == target.getType())) {
                    player.attack(other);
                }
            } finally {
                SWEEPING.set(false);
            }
        } else if (mode == 2) {
            attacker.setAbsorptionAmount(Math.min(attacker.getAbsorptionAmount() + 2, SOUL_HEARTS_MAX));
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        AwakenedTools.tooltip(stack, kind(), lines::add);
    }
}
