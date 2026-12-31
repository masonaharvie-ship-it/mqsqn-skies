package dev.mqsqn.skies;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.Map;

/** Saved lyric settings, mode list and presets. */
final class Lyrics {
    static final String[] MODES = {
        "Full Line", "Random Scatter", "Word Rain", "Orbit", "Constellation", "Floating Clouds", "Explosion", "Drifting Words",
        "Random Pop", "Spiral", "Ambient Scatter", "Meteor Words", "Gravity", "Anti-Gravity", "Starfield", "Teleport",
        "Particle Burst", "Magnetic", "Crosswind", "Rainstorm", "Firefly", "Karaoke", "Echo", "Reflection",
        "Perspective Tunnel", "Waveform", "Pendulum", "Parallax", "Pixel Dissolve", "Circular Formation", "Falling Stars", "Chaos Mix"};
    static final int FULL = 0, SCATTER = 1, RAIN = 2, ORBIT = 3, CONSTELLATION = 4, CLOUDS = 5, EXPLOSION = 6, DRIFT = 7,
        POP = 8, SPIRAL = 9, AMBIENT = 10, METEOR = 11, GRAVITY = 12, ANTIGRAVITY = 13, STARFIELD = 14, TELEPORT = 15,
        BURST = 16, MAGNETIC = 17, CROSSWIND = 18, STORM = 19, FIREFLY = 20, KARAOKE = 21, ECHO = 22, REFLECTION = 23,
        TUNNEL = 24, WAVE = 25, PENDULUM = 26, PARALLAX = 27, PIXEL = 28, CIRCLE = 29, FALLSTARS = 30, CHAOS = 31,
        SPIN = 32; // only used inside Chaos Mix

    static final String[] FONTS = {"Minecraft", "Poppins", "Logo"};
    static final String[] COLOR_NAMES = {"White", "Lavender", "Pink", "Rose", "Gold", "Lime", "Aqua", "Sky Blue", "Violet", "Orange"};
    static final int[] COLORS = {0xFFFFFF, 0xC9A8F5, 0xFF9BE0, 0xFF5C7A, 0xFFD45A, 0x9CFF6A, 0x5CFFF0, 0x8CC8FF, 0xB06CFF, 0xFFA04A};
    static final String[] DIRECTIONS = {"Natural", "Down", "Up", "Left", "Right"};

    /** Everything a preset stores. Sizes and distances are in degrees of sky. */
    static final class Look {
        public int fixed = -1; // -1 = the scattered modes, otherwise FixedLyrics.MODES
        public int mode = SCATTER, font = 1, color = 0, direction = 0, maxWords = 8, chaosTypes = 4;
        public float minSize = 2.2f, maxSize = 3.4f, minDist = 1.5f, maxDist = 30, scatter = .8f, opacity = 1,
            speed = 1, spawn = 1, randomness = .5f, rotation = 4, glow = .4f, trail = .5f, depth = .5f, fadeIn = .35f, fadeOut = .6f;
        public boolean randomMode, randomColors, randomSizes = true, randomSpeeds = true, calm = true;
    }

    static final class Settings {
        public boolean enabled, censor, threeStars, follow = true, newPositions = true, sample;
        public float yaw = 0, width = 100, low = 12, high = 48, offset = 0;
        public float fx = 0, fy = 28, move = 3, spacing = 1.6f, transition = .4f, prevOpacity = .45f, nextOpacity = .35f;
        public int align = 1, lines = 3;
        public String preset = "Dreamy";
        public Look look = new Look();
        public Map<String, Look> saved = new LinkedHashMap<>();
    }

    static final Map<String, Look> BUILT_IN = new LinkedHashMap<>();
    static {
        Look l;
        l = add("Dreamy", CLOUDS, 1); l.color = 1; l.glow = .7f; l.speed = .7f; l.fadeIn = .9f; l.fadeOut = 1.2f;
        l = add("Space", STARFIELD, 1); l.color = 7; l.depth = .9f; l.glow = .6f; l.scatter = 1;
        l = add("Minimal", FULL, 1); l.glow = 0; l.rotation = 0; l.randomSizes = false; l.minSize = 2.2f; l.maxSize = 2.6f; l.opacity = .9f;
        l = add("Cinematic", TUNNEL, 1); l.color = 4; l.rotation = 0; l.minSize = 2.8f; l.maxSize = 4; l.speed = .8f; l.fadeIn = .8f;
        l = add("Chaos", CHAOS, 0); l.calm = false; l.chaosTypes = 8; l.randomColors = true; l.speed = 1.3f; l.rotation = 15; l.randomness = 1;
        l = add("Cloudy", CLOUDS, 1); l.speed = .5f; l.minSize = 2.8f; l.maxSize = 4.2f; l.maxWords = 6; l.opacity = .85f; l.glow = .3f;
        l = add("Retro", WAVE, 0); l.color = 9; l.glow = .2f; l.rotation = 0;
        l = add("Neon", ECHO, 2); l.color = 6; l.glow = 1; l.randomColors = true; l.depth = .8f;
        l = add("Ambient", AMBIENT, 1); l.opacity = .7f; l.speed = .6f; l.maxWords = 6; l.spawn = .7f; l.fadeIn = 1.2f; l.fadeOut = 1.5f;
        l = add("Romantic", PENDULUM, 2); l.color = 2; l.glow = .8f; l.speed = .7f; l.rotation = 6;
    }
    private static Look add(String name, int mode, int font) {
        Look l = new Look(); l.mode = mode; l.font = font; BUILT_IN.put(name, l); return l;
    }

    static Look copy(Look l) { Gson g = new Gson(); return g.fromJson(g.toJson(l), Look.class); }

    static void load(Settings s, String name) {
        Look l = s.saved.containsKey(name) ? s.saved.get(name) : BUILT_IN.get(name);
        if (l != null) { s.look = copy(l); s.preset = name; }
    }
}
