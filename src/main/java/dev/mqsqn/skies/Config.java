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
    public float master = .5f, menuScale = 1, menuOpacity = .3f;
    public boolean skies = true, particles = true, backdrop = true;
    public Map<Integer, SkyOpts> skyOpts = new HashMap<>();
    public Map<String, PartOpts> active = new LinkedHashMap<>();
    public Set<Integer> favorites = new HashSet<>();

    public boolean payments = true, popup = true, popupTop;
    public String sound = "cash_register", bigSound = "jackpot";
    public float volume = .8f, pitch = 1, popupSeconds = 5, popupScale = 1, popupOpacity = 1, popupParticles = 1;
    public double soundMin = 1, popupMin = 1e6, enhancedAt = 1e6, epicAt = 1e8, legendaryAt = 1e9;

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
