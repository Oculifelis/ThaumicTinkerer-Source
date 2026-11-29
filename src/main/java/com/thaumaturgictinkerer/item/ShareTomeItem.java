package com.thaumaturgictinkerer.item;

import net.minecraft.world.InteractionResultHolder;
import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchProgression;
import com.thaumaturgictinkerer.TTComponents;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Tome of Research Sharing (TT SHARE_TOME): the first player to use a blank tome writes their completed research into
 * it; anyone else who uses it learns all of it.
 */
public class ShareTomeItem extends Item {
    public ShareTomeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        IPlayerKnowledge knowledge = KnowledgeAccess.of(sp);
        TTComponents.SharedResearch written = stack.get(TTComponents.SHARED_RESEARCH.get());
        if (written == null || written.owner().equals(sp.getName().getString())) {
            List<ResourceLocation> done = knowledge.knownEntries().stream().filter(knowledge::hasCompleted).sorted().toList();
            stack.set(TTComponents.SHARED_RESEARCH.get(), new TTComponents.SharedResearch(sp.getName().getString(), done));
            sp.sendSystemMessage(Component.translatable("message.thaumaturgictinkerer.share_tome.write", done.size()));
        } else {
            int learned = 0;
            for (ResourceLocation id : written.research()) {
                if (!knowledge.hasCompleted(id)) {
                    ResearchProgression.grant(sp, id);
                    learned++;
                }
            }
            sp.sendSystemMessage(Component.translatable("message.thaumaturgictinkerer.share_tome.sync", learned, written.owner()));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        TTComponents.SharedResearch written = stack.get(TTComponents.SHARED_RESEARCH.get());
        tooltip.add(written == null ? Component.translatable("tooltip.thaumaturgictinkerer.share_tome.blank").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.thaumaturgictinkerer.share_tome.owner", written.owner(), written.research().size())
                        .withStyle(ChatFormatting.GRAY));
    }
}
