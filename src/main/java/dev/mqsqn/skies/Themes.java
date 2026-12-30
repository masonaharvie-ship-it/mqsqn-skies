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
        t("Magical Stardust",3,0x22065A,0x9A2AD8,0xC040FF,NEBULA,DUST,0xF0B8FF,"Sparkling magical dust."),
        t("Fairy Dust",3,0x3A0A8A,0xC050E8,0xE878FF,HEARTS,DUST,0xFFE8FF,"Tiny lights dancing."),
        t("Moonlight",3,0x040C34,0x2C4A9A,0x6A9AFF,MOON,STAR,0xD8E8FF,"Pale light and falling stars."),
        t("Mystic Purple",3,0x1C044A,0x7A1AC8,0x9B30FF,CLOUDS,DUST,0xC880FF,"Deep violet clouds."),
        t("Celestial",3,0x06104A,0x2A50B0,0x88B0FF,PLANET,STAR,0xFFF4C0,"A heavenly star field."),
        t("Dreamscape",3,0x6A4AC0,0xFFA8D0,0xFF90D8,CLOUDS,BUBBLE,0xFFD8F0,"Pastel clouds and bubbles."),
        t("Lavender Dreams",2,0x3A2A78,0xB89AE8,0xB08CFF,FLOWERS,DUST,0xE0C8FF,"Calm lavender haze."),
        t("Cherry Blossom Night",2,0x0E0430,0x6A1C6A,0xFF6AC0,TREE,PETAL,0xFF7AC8,"Pink petals under a night moon."),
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

    /** Theme artwork: index matches textures/gui/t<n>.png. */
    static void art(GuiGraphics g, int id, float x, float y, float w, float h, float a) {
        Art.draw(g, "t" + id, 264, 162, x, y, w, h, rgb(0xFFFFFF, a));
    }

    private static String spriteName(int kind) {
        return switch (kind) {
            case PETAL -> "petal"; case SNOW -> "snow"; case LEAF -> "leaf"; case BUBBLE -> "bubble";
            case BUTTERFLY -> "butterfly"; case HEART -> "heart"; case STAR -> "spark"; default -> "glow";
        };
    }

    /** Flower, frost or light clusters hugging the menu edges. */
    static void corners(GuiGraphics g, Theme th, float w, float h, float a) {
        if (!Config.get.themeParticles) return;
        int kind = th.particle();
        boolean flowers = kind == PETAL;
        String name = flowers ? "blossom" : spriteName(kind);
        int tex = flowers ? 96 : 64;
        float[][] spots = {{0, 8}, {w - 4, h - 6}, {4, h - 4}};
        float t = (float) now();
        for (int s = 0; s < spots.length; s++) {
            Random r = new Random(s * 77L + 3);
            for (int i = 0; i < 11; i++) {
                float dist = r.nextFloat(), ang = r.nextFloat() * 6.283f;
                float x = spots[s][0] + (float) Math.cos(ang) * dist * 58, y = spots[s][1] + (float) Math.sin(ang) * dist * 34;
                float size = (28 - dist * 16) * (flowers ? 1 : .7f);
                int color = i % 3 == 0 ? mix(th.tint(), 0xFFFFFF, .5f) : th.tint();
                Art.sprite(g, "glow", 64, x, y, size * 1.8f, 0, 1, rgb(th.accent(), a * .35f));
                Art.sprite(g, name, tex, x, y, size, ang + (float) Math.sin(t * .8 + i) * .15f, 1, rgb(color, a * .95f));
            }
        }
    }

    /** Animated decorations over the menu, at different depths. */
    static void particles(GuiGraphics g, Theme th, float w, float h) {
        Config c = Config.get;
        if (!c.themeParticles) return;
        int kind = th.particle();
        double t = now() * c.pSpeed;
        Random r = new Random(kind * 31L + 5);
        int count = Math.round((kind == FIREWORK ? 40 : kind == BUTTERFLY ? 12 : kind == RAIN ? 80 : 48) * c.pDensity);
        boolean up = kind == EMBER || kind == BUBBLE || kind == HEART;
        boolean hover = kind == FIREFLY || kind == BUTTERFLY || kind == DUST || kind == STAR;
        for (int i = 0; i < count; i++) {
            float px = r.nextFloat(), py = r.nextFloat(), depth = .35f + r.nextFloat() * .65f, ph = r.nextFloat() * 6.283f;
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
            float x = frac(px + dx + sway) * (w + 30) - 15, y = frac(py + dy + (hover ? Math.cos(t * .7 * depth + ph) * .03 : 0)) * (h + 30) - 15;
            float s = (4 + depth * depth * 11) * c.pSize, a = c.pOpacity * (.4f + .6f * depth);
            float spin = ph + (float) t * (depth - .65f) * 2.5f;
            float flip = .35f + .65f * Math.abs((float) Math.sin(t * 2 * depth + ph));
            switch (kind) {
                case PETAL -> Art.sprite(g, "petal", 64, x, y, s * 1.25f, spin, flip, rgb(th.tint(), a));
                case LEAF -> Art.sprite(g, "leaf", 64, x, y, s * 1.3f, spin, flip, rgb(i % 3 == 0 ? 0xF0481E : i % 3 == 1 ? 0xFFC02A : th.tint(), a));
                case SNOW -> Art.sprite(g, depth > .65f ? "snow" : "glow", 64, x, y, s, spin * .4f, 1, rgb(th.tint(), a));
                case BUBBLE -> Art.sprite(g, "bubble", 64, x, y, s * 1.3f, 0, 1, rgb(th.tint(), a));
                case BUTTERFLY -> Art.sprite(g, "butterfly", 64, x, y, s * 1.8f, (float) Math.sin(t + ph) * .4f,
                    .25f + .75f * Math.abs((float) Math.sin(t * 7 * depth + ph)), rgb(th.tint(), a));
                case HEART -> Art.sprite(g, "heart", 64, x, y, s * 1.2f, (float) Math.sin(t + ph) * .3f, 1, rgb(th.tint(), a));
                case CONFETTI, FIREWORK -> Art.sprite(g, "glow", 64, x, y, s, spin * 3, .45f, rgb(java.awt.Color.HSBtoRGB(px, .55f, 1f), a));
                case RAIN -> Art.sprite(g, "glow", 64, x, y, s * 2.2f, c.pDirection >= 3 ? 1.571f : .25f, .12f, rgb(th.tint(), a));
                default -> {
                    float pulse = .6f + .4f * (float) Math.sin(t * 3 * depth + ph * 3);
                    Art.sprite(g, i % 4 == 0 ? "spark" : "glow", 64, x, y, s * 1.2f, 0, 1, rgb(th.tint(), a * pulse * Math.min(1, .4f + c.pIntensity * .6f)));
                }
            }
        }
        if (kind == STAR) { // shooting star
            float k = frac(now() * .22);
            if (k < .3f) Art.draw(g, "comet", 256, 96, w * (.2f + k * 1.6f), h * (.05f + k * .5f), 90 * c.pSize, 34 * c.pSize, rgb(0xFFFFFF, c.pOpacity * (1 - k / .3f)));
        }
        if (kind == FIREWORK) for (int i = 0; i < 2; i++) {
            float k = frac(t * .3 + i * .5);
            for (int j = 0; j < 18; j++) {
                double ang = j * .349;
                Art.sprite(g, "glow", 64, w * (i == 0 ? .2f : .78f) + (float) Math.cos(ang) * 60 * k, h * (i == 0 ? .22f : .3f) + (float) Math.sin(ang) * 60 * k + k * k * 14,
                    10 * (1 - k) + 3, 0, 1, rgb(i == 0 ? 0xFFD45A : 0xFF6AD0, c.pOpacity * (1 - k)));
            }
        }
    }
}
