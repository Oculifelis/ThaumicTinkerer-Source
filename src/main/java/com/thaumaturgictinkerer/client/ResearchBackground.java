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
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

/** Rebuild the tab from the active Thaumaturge texture unless a pack supplies our background directly. */
public final class ResearchBackground extends SimpleTexture {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceLocation BACKGROUND = ThaumaturgicTinkerer.id("textures/gui/research_back.png");
    private static final ResourceLocation SETTINGS = ThaumaturgicTinkerer.id("recolour/gui/research_back.json");

    private ResearchBackground() {
        super(BACKGROUND);
    }

    public static void register(TextureManager textures) {
        textures.register(BACKGROUND, new ResearchBackground());
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager manager) {
        if (manager.getResource(BACKGROUND).isPresent()) return super.getTextureImage(manager);   // drawn by a resource pack
        try {
            Plan plan = Plan.load(manager);
            TextureImage donor = TextureImage.load(manager, plan.source);
            plan.apply(donor.getImage());
            return donor;
        } catch (IOException | JsonParseException e) {
            LOG.warn("Could not recolour {}", BACKGROUND, e);
            NativeImage missing = new NativeImage(16, 16, false);   // an error here would drop this texture until a restart
            missing.fillRect(0, 0, 16, 16, 0xFFF800F8);
            return new TextureImage(null, missing);
        }
    }

    /** The image's pixels as ARGB rows; 1.21.1 keeps them as ABGR. */
    static int[] read(NativeImage image) {
        int[] px = image.getPixelsRGBA();
        for (int i = 0; i < px.length; i++) px[i] = swapRedBlue(px[i]);
        return px;
    }

    static void write(NativeImage image, int[] px) {
        int w = image.getWidth();
        for (int i = 0; i < px.length; i++) image.setPixelRGBA(i % w, i / w, swapRedBlue(px[i]));
    }

    private static int swapRedBlue(int c) {
        return c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16;
    }

    private record Plan(ResourceLocation source, double meanHue, double saturationScale) {
        static final Codec<Plan> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("source").forGetter(Plan::source),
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
