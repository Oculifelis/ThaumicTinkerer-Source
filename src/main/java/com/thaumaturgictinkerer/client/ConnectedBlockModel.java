package com.thaumaturgictinkerer.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** A full cube whose faces join the same block next to them. A model file with this loader names the five tiles. */
public final class ConnectedBlockModel implements IDynamicBakedModel {
    private static final ModelProperty<Long> JOINS = new ModelProperty<>();
    /** Quads by face, then quarter (4 is the whole face), then tile. */
    private final BakedQuad[][][] quads;
    private final TextureAtlasSprite particle;
    private final ItemTransforms transforms;

    private ConnectedBlockModel(BakedQuad[][][] quads, TextureAtlasSprite particle, ItemTransforms transforms) {
        this.quads = quads;
        this.particle = particle;
        this.transforms = transforms;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data.derive().with(JOINS, ConnectedFaces.key(level, pos, state)).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random, ModelData data, @Nullable RenderType renderType) {
        if (face == null) return List.of();
        Long joins = data.get(JOINS);
        long key = joins == null ? 0 : joins;
        BakedQuad[][] side = quads[face.ordinal()];
        if (ConnectedFaces.uniform(key, face)) return List.of(side[4][ConnectedFaces.tile(key, face, 0)]);
        return List.of(side[0][ConnectedFaces.tile(key, face, 0)], side[1][ConnectedFaces.tile(key, face, 1)],
                side[2][ConnectedFaces.tile(key, face, 2)], side[3][ConnectedFaces.tile(key, face, 3)]);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particle;
    }

    @Override
    public ItemTransforms getTransforms() {
        return transforms;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    public static final class Loader implements IGeometryLoader<Geometry> {
        @Override
        public Geometry read(JsonObject json, JsonDeserializationContext context) {
            return new Geometry();
        }
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        private static final String[] TILES = {"corner", "edge_h", "edge_v", "inner", "fill"};

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                               ModelState modelState, ItemOverrides overrides) {
            TextureAtlasSprite[] tiles = new TextureAtlasSprite[ConnectedFaces.TILES];
            for (int tile = 0; tile < tiles.length; tile++) tiles[tile] = sprites.apply(context.getMaterial(TILES[tile]));
            FaceBakery bakery = new FaceBakery();
            BakedQuad[][][] quads = new BakedQuad[6][5][ConnectedFaces.TILES];
            for (Direction face : Direction.values()) {
                for (int quarter = 0; quarter < 5; quarter++) {
                    float[][] box = ConnectedFaces.box(face, quarter);
                    BlockElementFace element = new BlockElementFace(face, -1, "", new BlockFaceUV(ConnectedFaces.uv(quarter), 0));
                    for (int tile = 0; tile < tiles.length; tile++) {
                        quads[face.ordinal()][quarter][tile] = bakery.bakeQuad(new Vector3f(box[0]), new Vector3f(box[1]), element,
                                tiles[tile], face, modelState, null, true);
                    }
                }
            }
            return new ConnectedBlockModel(quads, tiles[ConnectedFaces.CORNER], context.getTransforms());
        }
    }
}
