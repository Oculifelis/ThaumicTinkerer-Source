package com.thaumaturgictinkerer.client;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.joml.Vector3f;

/** A full cube whose faces join the same block next to them. A blockstate file names the five tiles. */
public final class ConnectedBlockModel implements DynamicBlockStateModel {
    /** Quads by face, then quarter (4 is the whole face), then tile. */
    private final BakedQuad[][][] quads;
    private final Material.Baked particle;
    private final ConcurrentHashMap<Long, BlockStateModelPart> parts = new ConcurrentHashMap<>();

    private ConnectedBlockModel(BakedQuad[][][] quads, Material.Baked particle) {
        this.quads = quads;
        this.particle = particle;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> out) {
        out.add(parts.computeIfAbsent(ConnectedFaces.key(level, pos, state), this::part));
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return new GeometryKey(this, ConnectedFaces.key(level, pos, state));
    }

    private record GeometryKey(ConnectedBlockModel model, long joins) {
    }

    private BlockStateModelPart part(long key) {
        QuadCollection.Builder builder = new QuadCollection.Builder();
        for (Direction face : Direction.values()) {
            BakedQuad[][] side = quads[face.ordinal()];
            if (ConnectedFaces.uniform(key, face)) {
                builder.addCulledFace(face, side[4][ConnectedFaces.tile(key, face, 0)]);
            } else {
                for (int quarter = 0; quarter < 4; quarter++) {
                    builder.addCulledFace(face, side[quarter][ConnectedFaces.tile(key, face, quarter)]);
                }
            }
        }
        return new SimpleModelWrapper(builder.build(), true, particle);
    }

    @Override
    public Material.Baked particleMaterial() {
        return particle;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return parts.computeIfAbsent(0L, this::part).materialFlags();
    }

    public record Unbaked(Material corner, Material edgeH, Material edgeV, Material inner, Material fill) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Material.CODEC.fieldOf("corner").forGetter(Unbaked::corner),
                Material.CODEC.fieldOf("edge_h").forGetter(Unbaked::edgeH),
                Material.CODEC.fieldOf("edge_v").forGetter(Unbaked::edgeV),
                Material.CODEC.fieldOf("inner").forGetter(Unbaked::inner),
                Material.CODEC.fieldOf("fill").forGetter(Unbaked::fill)).apply(i, Unbaked::new));

        @Override
        public MapCodec<Unbaked> codec() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            Material[] materials = {corner, edgeH, edgeV, inner, fill};
            Material.Baked[] tiles = new Material.Baked[ConnectedFaces.TILES];
            for (int tile = 0; tile < tiles.length; tile++) {
                tiles[tile] = baker.materials().get(materials[tile], () -> "connected block");
            }
            BakedQuad[][][] quads = new BakedQuad[6][5][ConnectedFaces.TILES];
            for (Direction face : Direction.values()) {
                for (int quarter = 0; quarter < 5; quarter++) {
                    float[][] box = ConnectedFaces.box(face, quarter);
                    float[] uv = ConnectedFaces.uv(quarter);
                    CuboidFace cuboid = new CuboidFace(face, CuboidFace.NO_TINT, "", new CuboidFace.UVs(uv[0], uv[1], uv[2], uv[3]), Quadrant.R0);
                    for (int tile = 0; tile < tiles.length; tile++) {
                        quads[face.ordinal()][quarter][tile] = FaceBakery.bakeQuad(baker, new Vector3f(box[0]), new Vector3f(box[1]),
                                cuboid, tiles[tile], face, BlockModelRotation.IDENTITY, null, true, 0);
                    }
                }
            }
            return new ConnectedBlockModel(quads, tiles[ConnectedFaces.CORNER]);
        }
    }
}
