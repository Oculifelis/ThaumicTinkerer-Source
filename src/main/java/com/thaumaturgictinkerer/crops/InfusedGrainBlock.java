package com.thaumaturgictinkerer.crops;

import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * Infused Grain (TT INFUSED_GRAIN_BLOCK). Grows only on Infused Farmland, by its block entity instead of random ticks.
 * Broken, it drops a seed of its aspect (bred into a compound aspect if the soil holds enough of a partner aspect);
 * fully grown it also leaves residue of its aspect in the soil and drops that aspect's harvest from the data map
 * {@code thaumaturgictinkerer:crop_loot}.
 */
public class InfusedGrainBlock extends CropBlock implements EntityBlock {
    public static final MapCodec<InfusedGrainBlock> CODEC = simpleCodec(InfusedGrainBlock::new);
    public static final EnumProperty<CropGenes.Look> LOOK = EnumProperty.create("look", CropGenes.Look.class);
    private static final int BREEDING_CHANCE = 10;

    public InfusedGrainBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LOOK, CropGenes.Look.GENERIC));
    }

    @Override
    public MapCodec<? extends CropBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOOK);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(TTKRegistry.INFUSED_FARMLAND.get());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return false;
    }

    /** TT cancels bone meal on infused grain (config cropsAllowBonemeal, default false); only the Hoe of Growth hurries it. */
    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return com.thaumaturgictinkerer.TTConfig.cropsAllowBonemeal() && super.isValidBonemealTarget(level, pos, state);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int age = Math.min(getMaxAge(), getAge(state) + Math.max(1, random.nextInt(4)));
        level.setBlock(pos, state.setValue(AGE, age), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return TTKRegistry.INFUSED_SEEDS.get();
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        ItemStack seed = new ItemStack(TTKRegistry.INFUSED_SEEDS.get());
        if (level.getBlockEntity(pos) instanceof InfusedGrainBlockEntity be) {
            InfusedSeedsItem.write(seed, be.aspect(), be.tendencies());
        }
        return seed;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InfusedGrainBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != TTKRegistry.INFUSED_GRAIN_BE.get() ? null
                : (l, p, s, be) -> InfusedGrainBlockEntity.serverTick(l, p, s, (InfusedGrainBlockEntity) be);
    }

    public static void onHarvest(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof InfusedGrainBlockEntity grain) || event.getState().getValue(AGE) < 7
                || !(event.getLevel().getBlockEntity(event.getPos().below()) instanceof InfusedFarmlandBlockEntity soil)) {
            return;
        }
        int earth = CropGenes.get(grain.tendencies(), "terra");
        for (int added = 1; added <= CropGenes.MAX_RESIDUE; added++) {
            soil.add(grain.aspect().toString());
            if (event.getLevel().getRandom().nextInt(55) >= earth) {
                break;
            }
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>();
        if (!(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof InfusedGrainBlockEntity grain)) {
            return drops;
        }
        Level level = params.getLevel();
        RandomSource random = level.getRandom();
        BlockPos pos = grain.getBlockPos();
        boolean ripe = isMaxAge(state);
        InfusedFarmlandBlockEntity soil = level.getBlockEntity(pos.below()) instanceof InfusedFarmlandBlockEntity f ? f : null;
        Map<String, Integer> genes = grain.tendencies();

        Identifier seedAspect = grain.aspect();
        if (ripe && soil != null) {
            int fire = CropGenes.get(genes, "ignis");
            for (Map.Entry<String, Integer> residue : soil.residue().entrySet()) {
                int amount = residue.getValue();
                Identifier partner = Identifier.tryParse(residue.getKey());
                if (partner != null && random.nextInt(BREEDING_CHANCE) < (fire + 1) * amount * amount) {
                    var bred = CropGenes.combine(level, partner, grain.aspect());
                    if (bred.isPresent()) {
                        seedAspect = bred.get();
                        break;
                    }
                }
            }
        }
        ItemStack seed = new ItemStack(TTKRegistry.INFUSED_SEEDS.get());
        InfusedSeedsItem.write(seed, seedAspect, genes);
        int entropy = CropGenes.get(genes, "perditio");
        while (seed.getCount() < seed.getMaxStackSize() && random.nextInt(10000) < entropy * entropy) {
            seed.grow(1);
        }
        drops.add(seed);

        if (ripe) {
            var loot = CropGenes.aspect(level, grain.aspect()).map(h -> h.getData(TTDataMaps.CROP_LOOT)).orElse(null);
            if (loot != null && !loot.isEmpty()) {
                int rolls = 0;
                do {
                    ItemStack harvest = TTDataMaps.CropLoot.pick(loot, level, random);
                    if (!harvest.isEmpty()) {
                        drops.add(harvest);
                    }
                } while (++rolls < 64 && random.nextInt(75) < CropGenes.get(genes, "ordo"));
            }
        }
        return drops;
    }
}
