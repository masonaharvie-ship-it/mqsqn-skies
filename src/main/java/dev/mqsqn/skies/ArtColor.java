package dev.mqsqn.skies;

import java.awt.Color;

/** Picks a glow colour from album artwork. Pure Java. */
final class ArtColor {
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
