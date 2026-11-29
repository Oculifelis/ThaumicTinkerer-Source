package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ichorium Hoe of the Conjurer (Kamitesque KT_ICHORIUMHOE_AWAKENED). Sneak-use cycles the {@code hoe_mode}
 * component: Normal tills; Mutate turns a sapling into a random block from {@code thaumaturgictinkerer:conjurer_saplings};
 * Galvanize swaps the drops of blocks in the {@code thaumaturgictinkerer:galvanize} data map (see KamiEvents);
 * Eliminate knocks the held item out of a creature's hand (30%, 5% for players; a miss costs a 30 s cooldown).
 */
public class ConjurerHoeItem extends HoeItem {
    public static final TagKey<Block> SAPLINGS = TagKey.create(Registries.BLOCK, ThaumaturgicTinkerer.id("conjurer_saplings"));

    public ConjurerHoeItem(Tier material, Properties properties) {
        super(material, properties);
    }

    public static KamiData.HoeMode mode(ItemStack stack) {
        return stack.getOrDefault(KamiData.HOE_MODE.get(), KamiData.HoeMode.NORMAL);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        KamiData.HoeMode next = mode(stack).next();
        stack.set(KamiData.HOE_MODE.get(), next);
        player.displayClientMessage(modeName(next), true);
        return InteractionResult.SUCCESS;
    }

    public static Component modeName(KamiData.HoeMode mode) {
        ChatFormatting color = switch (mode) {
            case NORMAL -> ChatFormatting.GRAY;
            case MUTATE -> ChatFormatting.DARK_RED;
            case GALVANIZE -> ChatFormatting.DARK_GREEN;
            case ELIMINATE -> ChatFormatting.BLUE;
        };
        return Component.translatable("tooltip.thaumaturgictinkerer.hoe_mode." + mode.getSerializedName()).withStyle(color);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        KamiData.HoeMode mode = mode(context.getItemInHand());
        if (mode == KamiData.HoeMode.NORMAL) {
            return super.useOn(context);
        }
        if (mode != KamiData.HoeMode.MUTATE) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(SAPLINGS)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            Optional<Holder<Block>> pick = BuiltInRegistries.BLOCK.getTag(SAPLINGS)
                    .flatMap(set -> set.getRandomElement(server.getRandom()));
            pick.ifPresent(block -> {
                BlockState next = block.value().defaultBlockState();
                if (next.canSurvive(server, pos)) {
                    server.setBlockAndUpdate(pos, next);
                    server.playSound(null, pos, TTSounds.WAND.get(), SoundSource.BLOCKS, 1f, 1f);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (mode(stack) != KamiData.HoeMode.ELIMINATE || target.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        float chance = target instanceof Player ? 0.05f : 0.3f;
        if (level.getRandom().nextFloat() < chance) {
            ItemStack held = target.getMainHandItem();
            target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            target.spawnAtLocation(held);
            if (target instanceof Mob mob) {
                mob.setCanPickUpLoot(false);
            }
            level.playSound(null, target.getX(), target.getY(), target.getZ(), TTSounds.HHOFF.get(), SoundSource.PLAYERS, 1f, 1f);
        } else {
            player.getCooldowns().addCooldown(stack.getItem(), 600);
        }
        return InteractionResult.SUCCESS;
    }
}
