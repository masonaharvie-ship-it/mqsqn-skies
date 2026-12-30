package dev.mqsqn.skies;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/** Menu-only looks: colours, a drawn scene and matching particles. Never touches the world sky. */
final class Themes {
    static final int PETAL = 0, SNOW = 1, LEAF = 2, EMBER = 3, BUBBLE = 4, FIREFLY = 5, BUTTERFLY = 6, HEART = 7,
        STAR = 8, FIREWORK = 9, DUST = 10, CONFETTI = 11, RAIN = 12;
    static final int TREE = 0, PINES = 1, PUMPKIN = 2, WOODS = 3, FLOWERS = 4, FLAKES = 5, SEA = 6, HEARTS = 7,
        BURSTS = 8, CLOUDS = 9, MOON = 10, NEBULA = 11, PLANET = 12, GRID = 13, AURORA = 14, SPIRAL = 15, BANDS = 16;
    static final String[] CATS = {"All", "Seasonal", "Nature", "Fantasy", "Space"};

    record Theme(String name, int cat, int top, int bottom, int accent, int scene, int particle, int tint, String about) {}

    private static Theme t(String n, int cat, int top, int bottom, int accent, int scene, int particle, int tint, String about) {
        return new Theme(n, cat, top, bottom, accent, scene, particle, tint, about);
    }

    static final Theme[] ALL = {
        t("Sakura Blossom",1,0x3A1466,0xC45BD8,0xE05CFF,TREE,PETAL,0xFF9BE0,"Falling cherry blossom petals."),
        t("Christmas Wonderland",1,0x0A1A55,0x3A5FB0,0x5C8CFF,PINES,SNOW,0xFFFFFF,"Snowfall over frosted pines."),
        t("Halloween",1,0x1C0A2E,0x8A3410,0xFF8A2A,PUMPKIN,EMBER,0xFF9A30,"Orange embers and a jack-o-lantern."),
        t("Autumn Leaves",1,0x3A0C12,0xD0551C,0xFF6A2C,WOODS,LEAF,0xFF9A2A,"Red and gold leaves tumbling."),
        t("Spring Bloom",1,0x2A55B8,0x9AD8E8,0x6AD86A,FLOWERS,PETAL,0xFFE27A,"A bright meadow in bloom."),
        t("Winter Frost",1,0x103A8A,0x7AC0F0,0x7AE0FF,FLAKES,SNOW,0xC8F4FF,"Crystal flakes and drifting ice."),
        t("Summer Sunset",1,0x5A1E5A,0xFF8A3A,0xFFA040,SEA,BUBBLE,0xFFD27A,"Warm sun on the water."),
        t("Valentine's",1,0x6A0E5A,0xFF5AB0,0xFF4FA8,HEARTS,HEART,0xFF8AD0,"Hearts floating upward."),
        t("New Year's",1,0x12063A,0x4A1C8A,0xD46AFF,BURSTS,FIREWORK,0xFFD45A,"Occasional fireworks and confetti."),
        t("Enchanted Forest",2,0x04182A,0x0E6A6A,0x2CE0C0,WOODS,FIREFLY,0xB8FF6A,"Fireflies among dark trees."),
        t("Ocean Breeze",2,0x0C3A9A,0x4AC0E8,0x38C8FF,SEA,BUBBLE,0xA8ECFF,"Soft bubbles rising."),
        t("Golden Sunset",2,0x6A2A22,0xF0A030,0xFFC040,CLOUDS,DUST,0xFFE08A,"Golden clouds and glowing motes."),
        t("Midnight Garden",2,0x080530,0x2E1878,0x7A5CFF,MOON,FIREFLY,0xC8A8FF,"A quiet moonlit garden."),
        t("Butterfly Garden",2,0x3A6AC8,0xC8D8A8,0xC86AFF,FLOWERS,BUTTERFLY,0xC87AFF,"Butterflies over the flowers."),
        t("Lavender Dreams",2,0x3A2A78,0xB89AE8,0xB08CFF,FLOWERS,DUST,0xE0C8FF,"Calm lavender haze."),
        t("Cherry Blossom Night",2,0x0E0430,0x6A1C6A,0xFF6AC0,TREE,PETAL,0xFF7AC8,"Pink petals under a night moon."),
        t("Magical Stardust",3,0x22065A,0x9A2AD8,0xC040FF,NEBULA,DUST,0xF0B8FF,"Sparkling magical dust."),
        t("Fairy Dust",3,0x3A0A8A,0xC050E8,0xE878FF,HEARTS,DUST,0xFFE8FF,"Tiny lights dancing."),
        t("Moonlight",3,0x040C34,0x2C4A9A,0x6A9AFF,MOON,STAR,0xD8E8FF,"Pale light and falling stars."),
        t("Mystic Purple",3,0x1C044A,0x7A1AC8,0x9B30FF,CLOUDS,DUST,0xC880FF,"Deep violet clouds."),
        t("Celestial",3,0x06104A,0x2A50B0,0x88B0FF,PLANET,STAR,0xFFF4C0,"A heavenly star field."),
        t("Dreamscape",3,0x6A4AC0,0xFFA8D0,0xFF90D8,CLOUDS,BUBBLE,0xFFD8F0,"Pastel clouds and bubbles."),
        t("Aurora",3,0x04142E,0x10507A,0x3AF0A8,AURORA,STAR,0xC8FFE8,"Northern lights overhead."),
        t("Phoenix",3,0x2A0404,0xC83A08,0xFF5020,CLOUDS,EMBER,0xFFC040,"Rising fire sparks."),
        t("Crystal Cave",3,0x041A38,0x3A2A9A,0x40E8FF,FLAKES,DUST,0x90FFF8,"Glinting crystals."),
        t("Rainy Night",2,0x0A1020,0x2A3A5A,0x6A8AC0,MOON,RAIN,0xA8C8FF,"Steady rain under the moon."),
        t("Bamboo Grove",2,0x06241A,0x3A8A4A,0x70E060,WOODS,LEAF,0x90E060,"Green leaves on the wind."),
        t("Deep Space",4,0x01020E,0x141A4A,0x5A70FF,PLANET,STAR,0xFFFFFF,"Stars and shooting stars."),
        t("Nebula",4,0x140432,0x8A1C7A,0xE050C0,NEBULA,DUST,0x80E8FF,"Colourful cosmic particles."),
        t("Supernova",4,0x1A0630,0xD06028,0xFFB050,BURSTS,EMBER,0xFFE0A0,"Bright stellar bursts."),
        t("Cyber Neon",4,0x08021C,0x3A0A6A,0x00F0E0,GRID,RAIN,0xFF40D0,"Neon grid and digital rain."),
        t("Galaxy",4,0x08042A,0x3A1878,0x9A70FF,SPIRAL,STAR,0xE0D0FF,"A turning spiral galaxy."),
        t("Holographic",4,0x2A4A8A,0xC890E8,0x80F0F0,BANDS,CONFETTI,0xFFFFFF,"Iridescent shifting foil."),
        t("Cosmic Night",4,0x04041C,0x2A1060,0x7060E0,SPIRAL,DUST,0xB0A0FF,"Slow cosmic drift."),
        t("Solar Wind",4,0x2A0A04,0xE0901A,0xFFD030,BANDS,EMBER,0xFFF080,"Streams of solar sparks."),
        t("Red Planet",4,0x14040A,0x7A1C1C,0xFF4A4A,PLANET,DUST,0xFF9A70,"Dust around a distant world."),
    };

    static int rgb(int c, float a) { return (c & 0xFFFFFF) | Math.round(Math.max(.016f, Math.min(1, a)) * 255) << 24; }
    static int mix(int a, int b, float k) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
        return r;
    }
    private static float frac(double v) { return (float) (v - Math.floor(v)); }
    private static double now() { return (System.nanoTime() / 1.0e9) % 3600; }

    /** The scene behind cards, the preview and the whole menu. Shapes stay inside the box. */
    static void scene(GuiGraphics g, Theme th, float x, float y, float w, float h, float a) {
        g.fillGradient((int) x, (int) y, (int) (x + w), (int) (y + h), rgb(th.top(), a), rgb(th.bottom(), a));
        float t = (float) now();
        Random r = new Random(th.name().hashCode());
        int dark = mix(th.top(), 0, .45f);
        for (int i = 0; i < (w < 100 ? 6 : 18); i++)
            Ui.particle(g, x + 3 + r.nextFloat() * (w - 6), y + 3 + r.nextFloat() * h * .6f, 1 + r.nextFloat(), 1,
                rgb(0xFFFFFF, a * (.35f + .3f * (float) Math.sin(t * 2 + i))));
        switch (th.scene()) {
            case TREE -> {
                disc(g, x + w * .68f, y + h * .3f, h * .14f, 0xFFE0FF, a);
                Ui.fill(g, x + w * .08f, y + h * .3f, w * .04f, h * .7f, 2, rgb(dark, a));
                Ui.fill(g, x + w * .08f, y + h * .34f, w * .28f, h * .04f, 2, rgb(dark, a));
                for (int i = 0; i < 26; i++) disc(g, x + w * (.07f + r.nextFloat() * .32f), y + h * (.1f + r.nextFloat() * .36f), h * (.03f + r.nextFloat() * .05f), th.tint(), a * .85f);
                hills(g, x, y, w, h, dark, a);
            }
            case PINES -> {
                hills(g, x, y, w, h, 0xC8D8FF, a * .8f);
                for (int i = 0; i < 5; i++) pine(g, x + w * (.1f + i * .2f), y + h * .88f, h * (.3f + r.nextFloat() * .25f), w * .07f, dark, a);
            }
            case WOODS -> {
                for (int i = 0; i < 7; i++) {
                    float cx = x + w * (.08f + i * .14f), top = y + h * (.25f + r.nextFloat() * .25f);
                    Ui.fill(g, cx - w * .015f, top, w * .03f, y + h - top, 1, rgb(dark, a));
                    disc(g, cx, top, Math.min(w * .07f, h * .2f), mix(th.bottom(), dark, r.nextFloat() * .7f), a);
                }
                hills(g, x, y, w, h, dark, a);
            }
            case PUMPKIN -> {
                disc(g, x + w * .65f, y + h * .28f, h * .16f, 0xFFC040, a);
                hills(g, x, y, w, h, dark, a);
                disc(g, x + w * .28f, y + h * .72f, h * .17f, 0xF07010, a);
                Ui.fill(g, x + w * .27f, y + h * .5f, w * .02f, h * .08f, 1, rgb(0x3A6020, a));
                for (float dx : new float[] {-.05f, .03f}) Ui.fill(g, x + w * (.28f + dx), y + h * .67f, w * .03f, h * .05f, 1, rgb(0xFFF060, a));
                Ui.fill(g, x + w * .23f, y + h * .78f, w * .1f, h * .03f, 1, rgb(0xFFF060, a));
            }
            case FLOWERS -> {
                hills(g, x, y, w, h, mix(0x2A7A3A, th.top(), .3f), a);
                for (int i = 0; i < 22; i++) disc(g, x + w * (.05f + r.nextFloat() * .9f), y + h * (.72f + r.nextFloat() * .22f), h * .025f, i % 3 == 0 ? 0xFFFFFF : th.tint(), a);
            }
            case FLAKES -> {
                for (int i = 0; i < 3; i++) {
                    float cx = x + w * (.22f + i * .28f), cy = y + h * (.3f + (i % 2) * .15f), s = h * .13f;
                    for (int k = 0; k < 3; k++) line(g, cx, cy, s * 2, 1.2f, k * 1.047f + t * .1f, rgb(0xFFFFFF, a));
                }
                hills(g, x, y, w, h, 0xA8D0FF, a * .7f);
            }
            case SEA -> {
                disc(g, x + w * .5f, y + h * .5f, h * .15f, 0xFFF0A0, a);
                Ui.fill(g, x, y + h * .6f, w, h * .4f, 0, rgb(dark, a * .85f));
                for (int i = 0; i < 9; i++) Ui.fill(g, x + w * (.3f + r.nextFloat() * .3f), y + h * (.64f + i * .035f), w * .1f, 1, 0, rgb(th.tint(), a * (.5f + .4f * (float) Math.sin(t * 2 + i))));
            }
            case HEARTS -> { for (int i = 0; i < 4; i++) heart(g, x + w * (.2f + i * .2f), y + h * (.35f + .08f * (float) Math.sin(t + i * 2)), h * (i == 1 ? .14f : .08f), rgb(th.tint(), a)); }
            case BURSTS -> { for (int i = 0; i < 3; i++) burst(g, x + w * (.22f + i * .28f), y + h * (.34f + (i % 2) * .1f), h * .22f, frac(t * .35 + i * .33), i == 1 ? 0xFFD45A : th.accent(), a); }
            case CLOUDS -> { for (int i = 0; i < 16; i++) disc(g, x + w * (.12f + r.nextFloat() * .76f) + (float) Math.sin(t * .2 + i) * w * .015f, y + h * (.68f + r.nextFloat() * .2f), h * (.07f + r.nextFloat() * .05f), mix(th.bottom(), 0xFFFFFF, .15f + r.nextFloat() * .3f), a * .6f); }
            case MOON -> { disc(g, x + w * .5f, y + h * .3f, h * .16f, 0xE8E8FF, a); hills(g, x, y, w, h, dark, a); }
            case NEBULA -> { for (int i = 0; i < 9; i++) Ui.particle(g, x + w * (.25f + r.nextFloat() * .5f), y + h * (.3f + r.nextFloat() * .4f), h * .25f, 1, rgb(i % 2 == 0 ? th.accent() : th.tint(), a * .25f)); }
            case PLANET -> {
                disc(g, x + w * .68f, y + h * .38f, h * .18f, th.accent(), a);
                line(g, x + w * .68f, y + h * .38f, h * .65f, 2, -.3f, rgb(th.tint(), a * .8f));
            }
            case GRID -> {
                for (int i = 0; i < 6; i++) Ui.fill(g, x, y + h * (.55f + i * i * .018f), w, 1, 0, rgb(th.tint(), a * .8f));
                for (int i = 0; i <= 8; i++) Ui.fill(g, x + w * i / 8f - (i == 8 ? 1 : 0), y + h * .55f, 1, h * .45f, 0, rgb(th.accent(), a * .6f));
            }
            case AURORA -> {
                for (int i = 0; i < 24; i++) Ui.fill(g, x + w * i / 24f, y + h * (.18f + .12f * (float) Math.sin(t * .6 + i * .4)), w / 30f, h * .4f, 2, rgb(mix(th.accent(), 0x9A50FF, i / 24f), a * .35f));
                hills(g, x, y, w, h, dark, a);
            }
            case SPIRAL -> {
                for (int i = 0; i < (w < 100 ? 30 : 70); i++) {
                    float d = i / (w < 100 ? 30f : 70f), ang = d * 9 + (i % 2) * 3.14159f + t * .15f;
                    Ui.particle(g, x + w * .5f + (float) Math.cos(ang) * d * w * .36f, y + h * .46f + (float) Math.sin(ang) * d * h * .3f, 2.2f - d, 1, rgb(mix(0xFFFFFF, th.accent(), d), a));
                }
            }
            default -> { for (int i = 0; i < 30; i++) Ui.fill(g, x + w * i / 30f, y + h * (.3f + .18f * (float) Math.sin(t + i * .3)), w / 30f, h * .2f, 0, rgb(java.awt.Color.HSBtoRGB(i / 30f + t * .03f, .5f, 1f), a * .45f)); }
        }
    }

    private static void disc(GuiGraphics g, float cx, float cy, float r, int color, float a) { Ui.fill(g, cx - r, cy - r, r * 2, r * 2, r, rgb(color, a)); }
    private static void hills(GuiGraphics g, float x, float y, float w, float h, int color, float a) {
        int n = w < 100 ? 12 : 32;
        for (int i = 0; i < n; i++) {
            float top = h * (.82f + .05f * (float) Math.sin(i * 14.4 / n) + .03f * (float) Math.sin(i * 41.6 / n));
            Ui.fill(g, x + w * i / n, y + top, w / n + .3f, h - top, 0, rgb(color, a));
        }
    }
    private static void pine(GuiGraphics g, float cx, float base, float height, float half, int color, float a) {
        for (int i = 0; i < 8; i++) {
            float hw = half * (i + 1) / 8f;
            Ui.fill(g, cx - hw, base - height + height * i / 8f, hw * 2, height / 8f + .5f, 0, rgb(color, a));
        }
    }
    private static void line(GuiGraphics g, float cx, float cy, float len, float thick, float angle, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(angle);
        Ui.fill(g, -len / 2, -thick / 2, len, thick, thick / 2, color);
        g.pose().popMatrix();
    }
    private static void heart(GuiGraphics g, float cx, float cy, float s, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(.7854f);
        Ui.fill(g, -s * .6f, -s * .6f, s * 1.2f, s * 1.2f, 1, color);
        Ui.fill(g, -s * 1.2f, -s * .6f, s * 1.2f, s * 1.2f, s * .6f, color);
        Ui.fill(g, -s * .6f, -s * 1.2f, s * 1.2f, s * 1.2f, s * .6f, color);
        g.pose().popMatrix();
    }
    private static void burst(GuiGraphics g, float cx, float cy, float r, float k, int color, float a) {
        for (int i = 0; i < 14; i++) {
            double ang = i * .4488;
            Ui.particle(g, cx + (float) Math.cos(ang) * r * k, cy + (float) Math.sin(ang) * r * k, 2.5f * (1 - k) + .8f, 1, rgb(color, a * (1 - k)));
        }
    }

    /** Animated theme decorations over the menu, at three depths. */
    static void particles(GuiGraphics g, Theme th, float w, float h) {
        Config c = Config.get;
        if (!c.themeParticles) return;
        int kind = th.particle();
        double t = now() * c.pSpeed;
        Random r = new Random(kind * 31L + 5);
        int count = Math.round((kind == FIREWORK ? 40 : kind == BUTTERFLY ? 14 : 70) * c.pDensity);
        boolean up = kind == EMBER || kind == BUBBLE || kind == HEART;
        boolean hover = kind == FIREFLY || kind == BUTTERFLY || kind == DUST || kind == STAR;
        for (int i = 0; i < count; i++) {
            float px = r.nextFloat(), py = r.nextFloat(), depth = .4f + r.nextFloat() * .6f, ph = r.nextFloat() * 6.283f;
            double move = t * depth * (kind == RAIN ? .5 : hover ? .01 : .06);
            float dx = 0, dy = 0;
            switch (c.pDirection) {
                case 1 -> dy = (float) move;
                case 2 -> dy = -(float) move;
                case 3 -> dx = -(float) move;
                case 4 -> dx = (float) move;
                default -> { dy = (float) (up ? -move : move); if (kind == PETAL || kind == LEAF) dx = (float) move * .5f; }
            }
            float sway = kind == RAIN ? 0 : (float) Math.sin(t * depth + ph) * .025f * c.pIntensity;
            float x = frac(px + dx + sway) * (w + 20) - 10, y = frac(py + dy + (hover ? Math.cos(t * .7 * depth + ph) * .03 : 0)) * (h + 20) - 10;
            float s = (2 + depth * 4) * c.pSize, a = c.pOpacity * (.4f + .6f * depth);
            float spin = ph + (float) t * depth * .8f;
            switch (kind) {
                case PETAL, LEAF -> {
                    int col = kind == LEAF ? (i % 3 == 0 ? 0xE83A1A : i % 3 == 1 ? 0xFFC02A : th.tint()) : th.tint();
                    g.pose().pushMatrix();
                    g.pose().translate(x, y);
                    g.pose().rotate(spin);
                    Ui.fill(g, -s, -s * .55f, s * 2, s * 1.1f, s * .55f, rgb(col, a));
                    Ui.fill(g, -s * .5f, -.4f, s, .8f, 0, rgb(0xFFFFFF, a * .5f));
                    g.pose().popMatrix();
                }
                case SNOW -> {
                    if (depth > .75f) for (int k = 0; k < 3; k++) line(g, x, y, s * 1.8f, .8f, spin * .3f + k * 1.047f, rgb(th.tint(), a));
                    else disc(g, x, y, s * .4f, th.tint(), a);
                }
                case BUBBLE -> { Ui.outline(g, x - s, y - s, s * 2, s * 2, s, rgb(th.tint(), a)); disc(g, x - s * .35f, y - s * .35f, s * .18f, 0xFFFFFF, a); }
                case BUTTERFLY -> {
                    float flap = .35f + .65f * Math.abs((float) Math.sin(t * 7 * depth + ph));
                    disc(g, x - s * flap, y, s * flap, th.tint(), a);
                    disc(g, x + s * flap, y, s * flap, th.tint(), a);
                    Ui.fill(g, x - .5f, y - s, 1, s * 2, .5f, rgb(0x20102A, a));
                }
                case HEART -> heart(g, x, y, s * .7f, rgb(th.tint(), a));
                case CONFETTI -> line(g, x, y, s * 1.6f, s * .6f, spin * 3, rgb(java.awt.Color.HSBtoRGB(px, .5f, 1f), a));
                case RAIN -> line(g, x, y, s * 3, .8f, c.pDirection >= 3 ? 0 : 1.5708f, rgb(th.tint(), a * .7f));
                case FIREWORK -> line(g, x, y, s, s * .4f, spin * 3, rgb(java.awt.Color.HSBtoRGB(px, .6f, 1f), a * .8f));
                default -> {
                    float pulse = .6f + .4f * (float) Math.sin(t * 3 * depth + ph * 3);
                    Ui.particle(g, x, y, s * (kind == FIREFLY ? 1.4f : 1), 1, rgb(th.tint(), a * pulse * Math.min(1, .4f + c.pIntensity * .6f)));
                }
            }
        }
        if (kind == STAR) { // shooting star
            float k = frac(now() * .22);
            if (k < .3f) line(g, w * (.2f + k * 1.6f), h * (.08f + k * .9f), 50 * c.pSize, 1.3f, .45f, rgb(0xFFFFFF, c.pOpacity * (1 - k / .3f)));
        }
        if (kind == FIREWORK) for (int i = 0; i < 2; i++) {
            float k = frac(t * .3 + i * .5);
            burst(g, w * (i == 0 ? .2f : .78f), h * (i == 0 ? .22f : .3f), 55 * c.pSize, k, i == 0 ? 0xFFD45A : 0xFF6AD0, c.pOpacity);
        }
    }
}
