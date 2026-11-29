package com.thaumaturgictinkerer.crops;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;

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
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        residue = new HashMap<>(input.read("residue", CropGenes.TENDENCIES_CODEC).orElse(Map.of()));
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.store("residue", CropGenes.TENDENCIES_CODEC, residue);
    }
}
