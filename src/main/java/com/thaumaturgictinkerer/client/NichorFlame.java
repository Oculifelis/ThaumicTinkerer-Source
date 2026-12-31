package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Nichor's look: camera-facing planes for a halo, a flame with a second one behind it, sparks and small arcs.
 * The sheet and the vertex colours are premultiplied, so a vertex alpha of 0 adds light and anything above it covers.
 * Everything is worked out from the game time, so nothing has to be stored or ticked.
 */
final class NichorFlame {
    /** How many sparks and arcs the Particles video setting allows. */
    static final int NONE = 0, FEWER = 1, FULL = 2;
    /** Sparks and arcs are left out beyond this distance, like vanilla particles. */
    static final double DETAIL_DISTANCE = 32;

    private static final int FRAMES = 48;
    private static final int LIGHT = 0xF000F0;
    private static final float TAU = (float) (Math.PI * 2);
    private static final float SHEET_W = 128, SHEET_H = 1152, INSET = 0.02f, PIXEL = 1 / 16f;
    private static final float[][] SPARK_COLOURS = {{1f, .898f, .541f}, {.969f, .71f, .11f}, {.561f, 1f, .918f}};
    private static final float[] ARC_FADE = {1f, 1f, .8f, .8f, .4f};
    private static final float[] ARC_TURNS = {-.9f, -.4f, .5f, .9f};

    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    /** Camera position measured from the block's corner. */
    private final Vector3f camera;
    private final Vector3f right, up;
    private long random;

    private NichorFlame(PoseStack.Pose pose, VertexConsumer out, Vector3f camera, Quaternionf facing) {
        this.pose = pose;
        this.out = out;
        this.camera = camera;
        this.right = facing.transform(new Vector3f(1, 0, 0));
        this.up = facing.transform(new Vector3f(0, 1, 0));
    }

    static void draw(PoseStack.Pose pose, VertexConsumer out, Vector3f camera, Quaternionf facing, long gameTime, float partial, long seed, int detail) {
        NichorFlame flame = new NichorFlame(pose, out, camera, facing);
        // Neighbouring Nichors start at different points of the loop.
        long tick = gameTime + Math.floorMod(mix(seed), FRAMES);
        flame.halo((Math.floorMod(tick, FRAMES) + partial) / FRAMES);
        int frame = Math.floorMod(tick, FRAMES);
        // .37 of the loop is 18 frames.
        flame.flame((frame + 18) % FRAMES, 1.65f, .38f, .12f, .24f);
        flame.flame(frame, 1.5f, .86f, .75f, .3f);
        if (detail == NONE) return;
        flame.sparks(tick, partial, seed, detail == FULL ? 16 : 6);
        flame.arcs(tick, seed, detail == FULL ? 4 : 2);
    }

    private void halo(float t) {
        float size = 2.6f * (1 + .06f * (float) Math.sin(TAU * 2 * t) + .03f * (float) Math.sin(TAU * 5 * t));
        plane(.5f, .5f, .5f, size, .75f, 48, 0, 40, .34f, .17f, .04f, 0);
    }

    private void flame(int frame, float size, float opacity, float glow, float pull) {
        plane(.5f, .62f, .5f, size, pull, 0, frame * 24, 24, opacity, opacity, opacity, opacity);
        plane(.5f, .62f, .5f, size, pull, 24, frame * 24, 24, glow, glow, glow, 0);
    }

    private void sparks(long tick, float partial, long seed, int count) {
        for (int i = 0; i < count; i++) {
            long born = tick - (long) i * FRAMES / count;
            random = mix(seed + i * 31L + Math.floorDiv(born, FRAMES) * 7919L);
            float turn = next() * TAU, radius = .1f + .22f * next(), rise = .5f + .5f * next(), life = 20 + (int) (next() * 14);
            float u = (Math.floorMod(born, FRAMES) + partial) / life;
            if (u >= 1) continue;
            float angle = turn + u * 2, r = radius + .15f * u, strength = 1 - u * u;
            float[] c = SPARK_COLOURS[i % 3];
            plane(.5f + (float) Math.cos(angle) * r, .35f + .95f * u * rise, .5f + (float) Math.sin(angle) * r, u < .45f ? 2 * PIXEL : PIXEL,
                    .3f, 96, 0, 8, c[0] * strength, c[1] * strength, c[2] * strength, 0);
        }
    }

    private void arcs(long tick, long seed, int count) {
        for (int i = 0; i < count; i++) {
            long born = tick - (long) i * FRAMES / count - 3L * (i % 2);
            int age = Math.floorMod(born, FRAMES);
            if (age >= ARC_FADE.length) continue;
            // The bolt jumps to a second shape after three ticks.
            random = mix(seed + 0x5DEECE66DL + i * 131L + Math.floorDiv(born, FRAMES) * 6841L + (age < 3 ? 0 : 1));
            float angle = next() * TAU, x = (float) Math.cos(angle) * 4.3f, y = (float) Math.sin(angle) * 4.3f;
            float pull = pull(.5f, .5f, .5f, .32f);
            int steps = 8 + (int) (next() * 4);
            for (int s = 0; s < steps; s++) {
                float strength = ARC_FADE[age] * (1 - .06f * s);
                quad(.5f, .5f, .5f, (Math.round(x) - .5f) * PIXEL, (Math.round(y) - .5f) * PIXEL, PIXEL, pull,
                        96, 0, 8, .729f * strength, .973f * strength, .941f * strength, 0);
                float step = angle + ARC_TURNS[(int) (next() * 4)];
                x += (float) Math.cos(step);
                y += (float) Math.sin(step);
            }
        }
    }

    private void plane(float x, float y, float z, float size, float towards, int u, int v, int cell, float r, float g, float b, float a) {
        quad(x, y, z, -size / 2, -size / 2, size, pull(x, y, z, towards), u, v, cell, r, g, b, a);
    }

    /**
     * Share of the way to the camera a plane is moved. It shrinks by the same share, so it looks identical but the floor and
     * walls beside the block no longer cut through it.
     */
    private float pull(float x, float y, float z, float towards) {
        float distance = camera.distance(x, y, z);
        return distance < 1e-3f ? 0 : Math.min(towards / distance, .5f);
    }

    private void quad(float x, float y, float z, float left, float bottom, float size, float pull, int u, int v, int cell,
            float r, float g, float b, float a) {
        float u0 = (u + INSET) / SHEET_W, u1 = (u + cell - INSET) / SHEET_W, v0 = (v + INSET) / SHEET_H, v1 = (v + cell - INSET) / SHEET_H;
        corner(x, y, z, left, bottom, pull, u0, v1, r, g, b, a);
        corner(x, y, z, left + size, bottom, pull, u1, v1, r, g, b, a);
        corner(x, y, z, left + size, bottom + size, pull, u1, v0, r, g, b, a);
        corner(x, y, z, left, bottom + size, pull, u0, v0, r, g, b, a);
    }

    private void corner(float x, float y, float z, float across, float along, float pull, float u, float v, float r, float g, float b, float a) {
        float px = x + right.x * across + up.x * along, py = y + right.y * across + up.y * along, pz = z + right.z * across + up.z * along;
        out.addVertex(pose, px + (camera.x - px) * pull, py + (camera.y - py) * pull, pz + (camera.z - pz) * pull)
                .setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(pose, 0, 1, 0);
    }

    private float next() {
        random = mix(random + 0x9E3779B97F4A7C15L);
        return (random >>> 40) / (float) (1L << 24);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
