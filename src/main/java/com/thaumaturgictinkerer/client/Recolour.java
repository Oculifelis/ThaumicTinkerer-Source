package com.thaumaturgictinkerer.client;

import java.util.List;

/**
 * Shifts the research background to a target mean hue or maps sprites onto colour ramps.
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

    /** The average is weighted by saturation, so greys do not count. */
    static void turnHue(int[] px, double target, double saturationScale) {
        double[] c = new double[3];
        double sin = 0, cos = 0;
        for (int p : px) {
            hsv(p, c);
            sin += Math.sin(c[0] * 2 * Math.PI) * c[1];
            cos += Math.cos(c[0] * 2 * Math.PI) * c[1];
        }
        double turn = target - Math.atan2(sin, cos) / (2 * Math.PI);
        for (int i = 0; i < px.length; i++) {
            hsv(px[i], c);
            px[i] = px[i] & 0xFF000000 | rgb(c[0] + turn, c[1] * saturationScale, c[2]);
        }
    }

    /** Hue, saturation and value, each 0 to 1. */
    private static void hsv(int rgb, double[] out) {
        double r = (rgb >> 16 & 0xFF) / 255.0, g = (rgb >> 8 & 0xFF) / 255.0, b = (rgb & 0xFF) / 255.0;
        double max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        out[2] = max;
        if (d == 0) {
            out[0] = out[1] = 0;
            return;
        }
        double h = r == max ? (g - b) / d : g == max ? 2 + (b - r) / d : 4 + (r - g) / d;
        h /= 6;
        out[0] = h - Math.floor(h);
        out[1] = d / max;
    }

    private static int rgb(double h, double s, double v) {
        h = (h - Math.floor(h)) * 6;
        int i = (int) h;
        double f = h - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        return switch (i % 6) {
            case 0 -> pack(v, t, p);
            case 1 -> pack(q, v, p);
            case 2 -> pack(p, v, t);
            case 3 -> pack(p, q, v);
            case 4 -> pack(t, p, v);
            default -> pack(v, p, q);
        };
    }

    private static int pack(double r, double g, double b) {
        return (int) Math.rint(r * 255) << 16 | (int) Math.rint(g * 255) << 8 | (int) Math.rint(b * 255);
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
