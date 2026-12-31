package dev.mqsqn.skies;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Synced lyrics from LRCLIB (free, no key). */
final class Lrc {
    record Line(double time, String text) {}
    record Song(List<Line> lines, String status, long fetched) {}

    private static final Map<String, Song> CACHE = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");

    static Song get(Media.Track t) {
        String key = t.key() + "\u0000" + Math.round(t.duration());
        Song s = CACHE.get(key);
        boolean retry = s != null && s.status().startsWith("Lyrics service") && System.currentTimeMillis() - s.fetched() > 15000;
        if (s != null && !retry) return s;
        if (CACHE.size() > 60) CACHE.clear();
        Song loading = new Song(List.of(), "Loading lyrics...", System.currentTimeMillis());
        CACHE.put(key, loading);
        Thread th = new Thread(() -> CACHE.put(key, fetch(t)), "mqsqnskies-lyrics");
        th.setDaemon(true);
        th.start();
        return loading;
    }

    static String clean(String title) {
        return title.replaceAll("(?i)\\s+-\\s+.*(remaster|version|edit|mix|live|mono|stereo).*$", "")
            .replaceAll("(?i)\\s*[(\\[](feat|ft|with)\\.? [^)\\]]*[)\\]]", "").strip();
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static Song fetch(Media.Track t) {
        try {
            String best = null;
            double bestDiff = 8; // seconds; further off is probably a different recording
            boolean plain = false;
            for (String title : new String[] {t.title(), clean(t.title())}) {
                HttpRequest req = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/search?track_name=" + enc(title)
                        + "&artist_name=" + enc(t.artist()))).timeout(Duration.ofSeconds(12))
                    .header("User-Agent", "MQSQNSkies/0.8.0 (Minecraft mod)").build();
                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) return new Song(List.of(), "Lyrics service error " + res.statusCode(), System.currentTimeMillis());
                JsonArray all = JsonParser.parseString(res.body()).getAsJsonArray();
                for (JsonElement el : all) {
                    JsonObject o = el.getAsJsonObject();
                    String synced = str(o, "syncedLyrics");
                    if (synced == null) { plain |= str(o, "plainLyrics") != null; continue; }
                    double d = o.has("duration") && !o.get("duration").isJsonNull() ? o.get("duration").getAsDouble() : 0;
                    double diff = t.duration() > 0 ? Math.abs(d - t.duration()) : 0;
                    if (diff < bestDiff) { bestDiff = diff; best = synced; }
                }
                if (best != null) return new Song(parse(best), "Synced lyrics found", System.currentTimeMillis());
            }
            return new Song(List.of(), plain ? "Only unsynced lyrics exist for this song" : "No synced lyrics for this song", System.currentTimeMillis());
        } catch (Exception e) {
            System.err.println("[mqsqnskies] lyrics: " + e);
            return new Song(List.of(), "Lyrics service unreachable, retrying", System.currentTimeMillis());
        }
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() && !o.get(key).getAsString().isBlank() ? o.get(key).getAsString() : null;
    }

    static List<Line> parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\\R")) {
            Matcher m = STAMP.matcher(raw);
            List<Double> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add(Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2)));
                end = m.end();
            }
            String text = raw.substring(end).replaceAll("<\\d+:[\\d.]+>", "").strip();
            for (double time : times) out.add(new Line(time, text));
        }
        out.sort(java.util.Comparator.comparingDouble(Line::time));
        return out;
    }
}
