package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Awakened Ichorium Pickaxe (TT ItemIchoriumPickAdv). Besides the area modes it can take bedrock: use it on bedrock
 * to pry the block out. Sneak-using it on the overworld's floor (the bottom five layers) opens a portal to the
 * Bedrock Dimension instead; inside that dimension the bedrock just crumbles.
 */
public class AwakenedPickItem extends net.minecraft.world.item.PickaxeItem implements AwakenedTools.Awakened {
    public AwakenedPickItem(Properties properties) {
        super(com.thaumaturgictinkerer.TTKRegistry.ICHORIUM, properties);
    }

    @Override
    public AwakenedTools.Kind kind() {
        return AwakenedTools.Kind.PICK;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return new net.minecraft.world.InteractionResultHolder<>(AwakenedArts.use(player, hand, AwakenedArts.Art.PICK), player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, ItemStack stack, int remaining) {
        AwakenedArts.preview(stack, user, getUseDuration(stack, user) - remaining, AwakenedArts.Art.PICK);
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity user) { return 72000; }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) { return net.minecraft.world.item.UseAnim.BOW; }

    @Override
    public void releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, int remaining) {
        AwakenedArts.release(stack, user, getUseDuration(stack,user) - remaining, AwakenedArts.Art.PICK);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !level.getBlockState(pos).is(Blocks.BEDROCK)) {
            if (player != null && player.isShiftKeyDown()) {
                if (level instanceof ServerLevel) AwakenedTools.cycle(player, context.getItemInHand(), kind());
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (!server.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (server.dimension().equals(BedrockDimension.LEVEL)) {
            if (pos.getY() <= BedrockDimension.TOP - 3) {
                server.destroyBlock(pos, false, player);
            }
        } else if (player.isShiftKeyDown() && server.dimension().equals(Level.OVERWORLD) && pos.getY() < server.getMinBuildHeight() + 5) {
            server.setBlockAndUpdate(pos, TTKRegistry.BEDROCK_PORTAL.get().defaultBlockState());
            server.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6f, 1.4f);
        } else {
            server.destroyBlock(pos, false, player);
            Block.popResource(server, pos, new ItemStack(Blocks.BEDROCK));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        AwakenedTools.mined(stack, level, state, pos, miner, kind());
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        AwakenedTools.tooltip(stack, kind(), lines::add);
    }
}
