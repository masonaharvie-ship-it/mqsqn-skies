package dev.mqsqn.skies;

import java.awt.Color;

/** Picks a glow colour from album artwork. Pure Java. */
final class ArtColor {
    /** Everything the card needs, derived so that the background stays dark and the text light. */
    record Palette(int background, int frost, int primary, int secondary, int text, int subtext, int track) {}

    static Palette palette(int primary, int secondary) {
        float[] a = Color.RGBtoHSB(primary >> 16 & 255, primary >> 8 & 255, primary & 255, null);
        float[] b = Color.RGBtoHSB(secondary >> 16 & 255, secondary >> 8 & 255, secondary & 255, null);
        boolean grey = a[1] < .15f; // black and white covers stay monochrome
        float s = grey ? 0 : 1, hb = grey ? a[0] : b[0];
        return new Palette(hsb(a[0], .65f * s, .15f), hsb(a[0], .45f * s, .8f), primary,
            hsb(hb, Math.min(.7f, b[1]) * s, 1), hsb(a[0], .04f * s, 1), hsb(hb, .2f * s, .97f), hsb(a[0], .4f * s, .6f));
    }

    private static int hsb(float h, float s, float v) { return Color.HSBtoRGB(h, s, v) & 0xFFFFFF; }

    /** {dominant, secondary} glow colours. */
    static int[] two(int[] argb) {
        int first = pick(argb);
        float[] f = Color.RGBtoHSB(first >> 16 & 255, first >> 8 & 255, first & 255, null);
        int[] rest = argb.clone();
        int left = 0;
        float[] hsb = new float[3];
        for (int i = 0; i < rest.length; i++) {
            Color.RGBtoHSB(rest[i] >> 16 & 255, rest[i] >> 8 & 255, rest[i] & 255, hsb);
            float d = Math.abs(hsb[0] - f[0]);
            if (Math.min(d, 1 - d) < .09f || hsb[1] < .25f || hsb[2] < .2f) rest[i] = 0; else left++;
        }
        // one-colour artwork: use a neighbouring shade, never an unrelated hue
        int second = left > argb.length * .04 ? pick(rest) : hsb(f[0] + .07f, f[1], 1);
        return new int[] {first, f[1] < .15f ? first : second};
    }

    /** The most prominent vivid hue, brightened enough to glow; soft white for grey artwork. */
    static int pick(int[] argb) {
        double[] weight = new double[24], r = new double[24], g = new double[24], b = new double[24];
        float[] hsb = new float[3];
        double total = 0;
        for (int p : argb) {
            if ((p >>> 24) < 128) continue;
            int red = p >> 16 & 255, green = p >> 8 & 255, blue = p & 255;
            Color.RGBtoHSB(red, green, blue, hsb);
            double w = hsb[1] * hsb[1] * hsb[2];
            int k = Math.min(23, (int) (hsb[0] * 24));
            weight[k] += w; r[k] += red * w; g[k] += green * w; b[k] += blue * w;
            total += w;
        }
        if (total < argb.length * .02) return 0xD8D8E8;
        int best = 0;
        for (int i = 1; i < 24; i++) if (weight[i] > weight[best]) best = i;
        Color.RGBtoHSB((int) (r[best] / weight[best]), (int) (g[best] / weight[best]), (int) (b[best] / weight[best]), hsb);
        return Color.HSBtoRGB(hsb[0], Math.max(.45f, Math.min(.85f, hsb[1])), Math.max(.85f, hsb[2])) & 0xFFFFFF;
    }
}
