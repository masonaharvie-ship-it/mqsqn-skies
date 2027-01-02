package dev.mqsqn.skies;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final class SkyOpts { public float speed = 1, brightness = 1, opacity = 1, glow = .7f, count = .5f, thickness = .5f; public boolean reverse; }
    public static final class PartOpts { public float intensity = 1, size = 1, speed = 1, opacity = 1; public boolean rainbow; }

    public int sky = 7, theme = 0;
    public float master = .5f, menuScale = 1, menuOpacity = .55f;
    public boolean skies = true, particles = true, backdrop = true;
    public Map<Integer, SkyOpts> skyOpts = new HashMap<>();
    public Map<String, PartOpts> active = new LinkedHashMap<>();
    public Set<Integer> favorites = new HashSet<>();

    public boolean payments = true;
    public String sound = "cash_register";
    public float volume = .8f;
    public double soundMin = 1;
    public boolean[] uiOn = {true, true, true, true, true, true};
    public float[] uiVolume = {.7f, .7f, .6f, .5f, .25f, .6f};
    public float logoGlow = .7f;
    public boolean glass = true, stars;
    public int style; // 1 once the MQSQN purple look has been switched on for an older config
    public boolean logoPulse = true;
    public int menuTheme = 0, pDirection = 0;
    public boolean themeParticles = true, seasonal;
    public float pDensity = .7f, pSpeed = 1, pSize = 1, pOpacity = .85f, pIntensity = 1;
    public Set<Integer> themeFavorites = new HashSet<>();
    public Lyrics.Settings lyrics = new Lyrics.Settings();
    public NowPlaying.Card card = new NowPlaying.Card();
    public BlockOverlay.Settings overlay = new BlockOverlay.Settings();

    public BlockOverlay.Puddle puddle = new BlockOverlay.Puddle();

    public Fx.Settings fx = new Fx.Settings();

    public Emotes.Settings dances = new Emotes.Settings();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mqsqnskies.json");
    public static Config get = load();

    public SkyOpts opts() { return skyOpts.computeIfAbsent(sky, k -> new SkyOpts()); }

    private static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) {
                    if (c.sky == 56) c.sky = 7; // removed sky
                    c.favorites.remove(56);
                    if (c.dances.slots.length != 8) c.dances.slots = java.util.Arrays.copyOf(c.dances.slots, 8);
                    if (c.style < 1) { c.glass = true; c.style = 1; }
                    return c;
                }
            }
        } catch (Exception e) { System.err.println("[mqsqnskies] bad config: " + e); }
        return new Config();
    }
    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(get)); }
        catch (Exception e) { System.err.println("[mqsqnskies] save failed: " + e); }
    }
}
