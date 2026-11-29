package com.thaumaturgictinkerer.crops;

import com.thaumaturgictinkerer.TTKRegistry;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Infused Farmland: the aspect residue (up to 20 points, keyed by aspect id) that harvested crops leave behind. */
public class InfusedFarmlandBlockEntity extends BlockEntity {
    Map<String, Integer> residue = new HashMap<>();

    public InfusedFarmlandBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.INFUSED_FARMLAND_BE.get(), pos, state);
    }

    public Map<String, Integer> residue() {
        return residue;
    }

    public void add(String aspect) {
        residue.merge(aspect, 1, Integer::sum);
        if (level != null) {
            residue = CropGenes.saturate(residue, CropGenes.MAX_RESIDUE, level.getRandom());
        }
        setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        residue = new HashMap<>(input.read("residue", CropGenes.TENDENCIES_CODEC).orElse(Map.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("residue", CropGenes.TENDENCIES_CODEC, residue);
    }
}
