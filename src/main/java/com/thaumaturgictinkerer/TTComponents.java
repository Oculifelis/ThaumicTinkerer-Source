package com.thaumaturgictinkerer;

import com.thaumaturgictinkerer.device.BlockMover;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components for the Thaumic Tinkerer devices (the Kamitesque ones live in KamiData). */
public final class TTComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumaturgicTinkerer.MODID);

    /** Transvector Connector: the block it was last bound to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> LINK =
            COMPONENTS.registerComponentType("link", b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    /** Soul Mould: the creature it was pressed against. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EntityType<?>>> SOUL_PATTERN =
            COMPONENTS.registerComponentType("soul_pattern", b -> b.persistent(BuiltInRegistries.ENTITY_TYPE.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ENTITY_TYPE)));

    /** Focus of Dislocation: the block it is carrying. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockMover>> DISLOCATED =
            COMPONENTS.registerComponentType("dislocated", b -> b.persistent(BlockMover.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(BlockMover.CODEC)));

    /** Focused/Dispersed Strike: who this weapon last hit and how many times in a row. */
    public record Streak(UUID target, int hits) {
        public static final Codec<Streak> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("target").forGetter(Streak::target),
                Codec.INT.fieldOf("hits").forGetter(Streak::hits)).apply(i, Streak::new));
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Streak>> STREAK =
            COMPONENTS.registerComponentType("strike_streak", b -> b.persistent(Streak.CODEC));

    /** Tunnel: the way the player faced when this tool last broke a block. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> TUNNEL_YAW =
            COMPONENTS.registerComponentType("tunnel_yaw", b -> b.persistent(Codec.FLOAT));

    /** Talisman of Remembrance: stored experience points, and whether it is soaking up more. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_XP =
            COMPONENTS.registerComponentType("stored_xp", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ABSORBING =
            COMPONENTS.registerComponentType("absorbing", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Tome of Research Sharing: whose research it holds. */
    public record SharedResearch(String owner, List<ResourceLocation> research) {
        public static final Codec<SharedResearch> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("owner").forGetter(SharedResearch::owner),
                ResourceLocation.CODEC.listOf().fieldOf("research").forGetter(SharedResearch::research)).apply(i, SharedResearch::new));
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SharedResearch>> SHARED_RESEARCH =
            COMPONENTS.registerComponentType("shared_research", b -> b.persistent(SharedResearch.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(SharedResearch.CODEC)));

    /** On/off switch for the Talisman of Remedium and the Cursed Spirit's Blade's soul reaping. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ACTIVE =
            COMPONENTS.registerComponentType("active", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Infused Seeds: the crop's aspect, and its primal tendencies (primal name to points). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> CROP_ASPECT =
            COMPONENTS.registerComponentType("crop_aspect", b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<String, Integer>>> TENDENCIES =
            COMPONENTS.registerComponentType("tendencies", b -> b.persistent(com.thaumaturgictinkerer.crops.CropGenes.TENDENCIES_CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(com.thaumaturgictinkerer.crops.CropGenes.TENDENCIES_CODEC)));

    private TTComponents() {
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
