package com.thaumaturgictinkerer.client;

import java.util.List;

/**
 * Gradient-maps a texture onto colour ramps, keeping every pixel's place, alpha and light-to-dark structure.
 * Each pixel goes to the first band whose hue, saturation and value ranges hold it; its brightness, taken
 * between the darkest and brightest pixels of that band, picks a colour along the band's ramp. Nothing is
 * matched by exact colour, so a redrawn source texture still comes out in the same colours. No Minecraft
 * types, so it can run outside the game.
 */
public final class Recolour {
    /** Ranges are inclusive, 0..1; a hue range with min above max wraps past red. Ramp colours are 0xRRGGBB, dark first. */
    public record Band(float[] hue, float[] saturation, float[] value, int[] ramp) {
        boolean holds(float[] hsv) {
            boolean hueIn = hue[0] <= hue[1] ? hsv[0] >= hue[0] && hsv[0] <= hue[1] : hsv[0] >= hue[0] || hsv[0] <= hue[1];
            return hueIn && hsv[1] >= saturation[0] && hsv[1] <= saturation[1] && hsv[2] >= value[0] && hsv[2] <= value[1];
        }
    }

    private Recolour() {}

    /** Recolours ARGB pixels in place; pixels no band holds keep their colour. */
    public static void apply(int[] argb, List<Band> bands) {
        int[] band = new int[argb.length];
        double[] lo = new double[bands.size()], hi = new double[bands.size()];
        java.util.Arrays.fill(lo, Double.POSITIVE_INFINITY);
        java.util.Arrays.fill(hi, Double.NEGATIVE_INFINITY);
        float[] hsv = new float[3];
        for (int p = 0; p < argb.length; p++) {
            band[p] = -1;
            if (argb[p] >>> 24 == 0) continue;
            hsv(argb[p], hsv);
            for (int b = 0; b < bands.size(); b++) {
                if (bands.get(b).holds(hsv)) {
                    band[p] = b;
                    double l = lum(argb[p]);
                    lo[b] = Math.min(lo[b], l);
                    hi[b] = Math.max(hi[b], l);
                    break;
                }
            }
        }
        for (int p = 0; p < argb.length; p++) {
            int b = band[p];
            if (b < 0) continue;
            double t = hi[b] - lo[b] < 1 ? 0.5 : (lum(argb[p]) - lo[b]) / (hi[b] - lo[b]);
            argb[p] = argb[p] & 0xFF000000 | ramp(bands.get(b).ramp(), t);
        }
    }

    static void hsv(int c, float[] out) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = (float) (g - b) / d;
            else if (max == g) h = 2 + (float) (b - r) / d;
            else h = 4 + (float) (r - g) / d;
            h /= 6;
            if (h < 0) h += 1;
        }
        out[0] = h;
        out[1] = max == 0 ? 0 : (float) d / max;
        out[2] = max / 255f;
    }

    static double lum(int c) {
        return 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255);
    }

    static int ramp(int[] ramp, double t) {
        if (ramp.length == 1) return ramp[0];
        double x = Math.max(0, Math.min(1, t)) * (ramp.length - 1);
        int i = Math.min((int) x, ramp.length - 2);
        double f = x - i;
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = ramp[i] >> shift & 255, b = ramp[i + 1] >> shift & 255;
            rgb |= (int) Math.round(a + (b - a) * f) << shift;
        }
        return rgb;
    }
}
