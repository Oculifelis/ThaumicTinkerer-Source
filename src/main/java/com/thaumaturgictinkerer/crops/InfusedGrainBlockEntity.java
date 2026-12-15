package com.thaumaturgictinkerer.crops;

import com.thaumaturgictinkerer.TTKRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;

/** One infused crop: its aspect and primal tendencies. It grows itself and swaps tendencies with its neighbours. */
public class InfusedGrainBlockEntity extends BlockEntity {
    public static final ResourceLocation DEFAULT = ResourceLocation.fromNamespaceAndPath("thaumaturge", "aer");
    ResourceLocation aspect = DEFAULT;
    Map<String, Integer> tendencies = new HashMap<>();

    public InfusedGrainBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.INFUSED_GRAIN_BE.get(), pos, state);
    }

    public ResourceLocation aspect() {
        return aspect;
    }

    public Map<String, Integer> tendencies() {
        return tendencies;
    }

    public void set(ResourceLocation aspect, Map<String, Integer> tendencies) {
        this.aspect = aspect;
        this.tendencies = CropGenes.normalizeGenes(tendencies);
        setChanged();
    }

    private void sync() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, InfusedGrainBlockEntity be) {
        var random = level.getRandom();
        int age = state.getValue(CropBlock.AGE);
        if (age < 7 && level.getMaxLocalRawBrightness(pos.above()) >= 9) {
            int water = CropGenes.get(be.tendencies, "aqua");
            if (random.nextInt(Math.max(1, (2510 - water * water) * 6)) == 0) {
                level.setBlock(pos, state.setValue(CropBlock.AGE, age + 1), Block.UPDATE_CLIENTS);
            }
        }
        int air = CropGenes.get(be.tendencies, "aer");
        if (random.nextInt(Math.max(1, (2550 - air * air) * 10)) != 0 || CropGenes.isPrimal(level, be.aspect)) {
            return;
        }
        for (Direction dir : Direction.values()) {
            if (!(level.getBlockEntity(pos.relative(dir)) instanceof InfusedGrainBlockEntity other)) {
                continue;
            }
            String gained;
            if (CropGenes.isPrimal(level, other.aspect)) {
                // A primal neighbour lends its own aspect, up to 5 points of it.
                gained = other.aspect.getPath();
                if (!List.of(CropGenes.PRIMALS).contains(gained) || CropGenes.get(be.tendencies, gained) >= 5) {
                    continue;
                }
            } else {
                // A compound neighbour gives up a point it holds at least as much of.
                if (other.tendencies.isEmpty()) {
                    return;
                }
                String[] keys = other.tendencies.keySet().toArray(String[]::new);
                gained = keys[random.nextInt(keys.length)];
                if (CropGenes.get(other.tendencies, gained) < CropGenes.get(be.tendencies, gained)) {
                    return;
                }
                other.tendencies.merge(gained, -1, Integer::sum);
                other.tendencies.values().removeIf(v -> v <= 0);
                other.sync();
            }
            be.tendencies.merge(gained, 1, Integer::sum);
            be.tendencies = CropGenes.saturate(be.tendencies, CropGenes.MAX_TENDENCIES, random);
            be.sync();
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.5);
            }
            return;
        }
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        aspect = input.read("aspect", ResourceLocation.CODEC).orElse(DEFAULT);
        tendencies = new HashMap<>(input.read("tendencies", CropGenes.TENDENCIES_CODEC).orElse(Map.of()));
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.store("aspect", ResourceLocation.CODEC, aspect);
        output.store("tendencies", CropGenes.TENDENCIES_CODEC, tendencies);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
