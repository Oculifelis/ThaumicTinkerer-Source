package com.thaumaturgictinkerer.client;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.io.IOException;
import java.io.Reader;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

/** Rebuild the tab from the active Thaumaturge texture unless a pack supplies our background directly. */
public final class ResearchBackground extends SimpleTexture {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Identifier BACKGROUND = ThaumaturgicTinkerer.id("textures/gui/research_back.png");
    private static final Identifier SETTINGS = ThaumaturgicTinkerer.id("recolour/gui/research_back.json");

    private ResearchBackground() {
        super(BACKGROUND);
    }

    public static void register(TextureManager textures) {
        // The texture manager loads this instance on the initial reload and on pack changes.
        textures.register(BACKGROUND, new ResearchBackground());
    }

    @Override
    public TextureContents loadContents(ResourceManager manager) throws IOException {
        if (manager.getResource(BACKGROUND).isPresent()) return super.loadContents(manager);   // drawn by a resource pack
        try {
            Plan plan = Plan.load(manager);
            TextureContents donor = TextureContents.load(manager, plan.source);
            plan.apply(donor.image());
            return donor;
        } catch (IOException | JsonParseException e) {
            LOG.warn("Could not recolour {}", BACKGROUND, e);
            return TextureContents.createMissing();
        }
    }

    /** The image's pixels as ARGB rows. */
    static int[] read(NativeImage image) {
        return image.getPixels();
    }

    static void write(NativeImage image, int[] px) {
        int w = image.getWidth();
        for (int i = 0; i < px.length; i++) image.setPixel(i % w, i / w, px[i]);
    }

    private record Plan(Identifier source, double meanHue, double saturationScale) {
        static final Codec<Plan> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("source").forGetter(Plan::source),
                Codec.doubleRange(0, 1).fieldOf("mean_hue").forGetter(Plan::meanHue),
                Codec.doubleRange(0, 1).fieldOf("saturation_scale").forGetter(Plan::saturationScale)
        ).apply(i, Plan::new));

        static Plan load(ResourceManager manager) throws IOException {
            try (Reader in = manager.openAsReader(SETTINGS)) {
                return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(in)).getOrThrow(IOException::new);
            }
        }

        void apply(NativeImage image) {
            int[] px = read(image);
            Recolour.turnHue(px, meanHue, saturationScale);
            write(image, px);
        }
    }
}
