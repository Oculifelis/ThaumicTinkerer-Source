package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Reinforced Phial, empty or holding a piece of a portal cut out with the Dimensional Cutter. A charged phial used on
 * a block in {@link #CUTTABLE} (Thaumaturge's warded glass) turns it into a Cut Portal block; used on anything else it
 * tears a Portal Rift open in front of that face. Either way the phial is spent.
 */
public class ReinforcedPhialItem extends Item {
    public static final TagKey<Block> CUTTABLE = TagKey.create(Registries.BLOCK, ThaumaturgicTinkerer.id("portal_cuttable"));

    private final DimensionHop.Kind kind;

    public ReinforcedPhialItem(Properties properties, DimensionHop.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (kind == null) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (level.getBlockState(pos).is(CUTTABLE)) {
            Block cut = kind == DimensionHop.Kind.NETHER ? TTKRegistry.PORTAL_NETHER_CUT.get() : TTKRegistry.PORTAL_END_CUT.get();
            level.destroyBlock(pos, false);
            level.setBlockAndUpdate(pos, cut.defaultBlockState());
        } else {
            PortalRiftEntity.open(level, pos.relative(context.getClickedFace()), kind);
        }
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
        if (player == null || !player.hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
