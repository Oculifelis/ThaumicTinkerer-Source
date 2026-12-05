package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

/**
 * Atlas source that makes one of our item sprites from another mod's texture, recoloured with {@link Recolour}.
 * The source is read through the resource manager on every atlas load, so resource packs that change it are
 * followed, F3+T included, and none of its pixels ship with this mod. A resource pack that draws our sprite
 * itself wins; when the source is missing, our own fallback texture is used as it is.
 */
public record RecolourSource(ResourceLocation source, ResourceLocation sprite, Optional<ResourceLocation> fallback,
                             List<Recolour.Band> bands) implements SpriteSource {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Codec<float[]> RANGE = Codec.FLOAT.listOf().comapFlatMap(
            l -> l.size() == 2 ? DataResult.success(new float[] {l.get(0), l.get(1)}) : DataResult.error(() -> "A range needs two numbers"),
            r -> List.of(r[0], r[1]));
    private static final Codec<Integer> COLOUR = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Not a colour: " + s);
        }
    }, c -> String.format("#%06x", c));
    private static final Codec<Recolour.Band> BAND = RecordCodecBuilder.create(i -> i.group(
            RANGE.optionalFieldOf("hue", new float[] {0, 1}).forGetter(Recolour.Band::hue),
            RANGE.optionalFieldOf("saturation", new float[] {0, 1}).forGetter(Recolour.Band::saturation),
            RANGE.optionalFieldOf("value", new float[] {0, 1}).forGetter(Recolour.Band::value),
            COLOUR.listOf(1, 64).xmap(l -> l.stream().mapToInt(Integer::intValue).toArray(), a -> Arrays.stream(a).boxed().toList())
                    .fieldOf("ramp").forGetter(Recolour.Band::ramp)
    ).apply(i, Recolour.Band::new));
    public static final MapCodec<RecolourSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("source").forGetter(RecolourSource::source),
            ResourceLocation.CODEC.fieldOf("sprite").forGetter(RecolourSource::sprite),
            ResourceLocation.CODEC.optionalFieldOf("fallback").forGetter(RecolourSource::fallback),
            BAND.listOf().fieldOf("bands").forGetter(RecolourSource::bands)
    ).apply(i, RecolourSource::new));
    public static final SpriteSourceType TYPE = new SpriteSourceType(CODEC);

    @Override
    public void run(ResourceManager manager, Output output) {
        if (manager.getResource(TEXTURE_ID_CONVERTER.idToFile(sprite)).isPresent()) return; // a resource pack drew it; the item folder source has it
        Optional<Resource> donor = manager.getResource(TEXTURE_ID_CONVERTER.idToFile(source));
        if (donor.isPresent()) {
            Resource resource = donor.get();
            output.add(sprite, loader -> loader.loadSprite(sprite, resource, (id, size, image, metadata) -> {
                recolour(image);
                return new SpriteContents(id, size, image, metadata);
            }));
            return;
        }
        Optional<Resource> own = fallback.flatMap(f -> manager.getResource(TEXTURE_ID_CONVERTER.idToFile(f)));
        if (own.isPresent()) output.add(sprite, own.get());
        else LOG.warn("No texture for {}: {} and its fallback are both missing", sprite, source);
    }

    private void recolour(NativeImage image) {
        int w = image.getWidth(), h = image.getHeight();
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = swapRedBlue(image.getPixelRGBA(x, y));
        Recolour.apply(px, bands);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setPixelRGBA(x, y, swapRedBlue(px[y * w + x]));
    }

    /** 1.21.1's NativeImage works in ABGR; Recolour in ARGB. The swap goes both ways. */
    private static int swapRedBlue(int c) {
        return c & 0xFF00FF00 | (c >> 16 & 0xFF) | (c & 0xFF) << 16;
    }

    @Override
    public SpriteSourceType type() {
        return TYPE;
    }
}
