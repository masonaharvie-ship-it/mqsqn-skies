package dev.mqsqn.skies;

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
import java.util.LinkedHashMap;
import java.util.Map;

/** Backup artwork from the public iTunes search, used when Windows supplies none. */
final class ArtLookup {
    private static final byte[] NONE = new byte[0];
    private static final Map<String, byte[]> CACHE = new LinkedHashMap<>(16, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, byte[]> e) { return size() > 30; }
    };
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
        .followRedirects(HttpClient.Redirect.NORMAL).build();

    /** The cover if already fetched, otherwise null; starts one fetch per song. */
    static byte[] get(String key, String title, String artist, String album) {
        synchronized (CACHE) {
            byte[] b = CACHE.get(key);
            if (b != null) return b.length == 0 ? null : b;
            CACHE.put(key, NONE);
        }
        Thread t = new Thread(() -> {
            try {
                byte[] found = fetch(title, artist, album);
                if (found != null) synchronized (CACHE) { CACHE.put(key, found); }
                else Media.artStatus = "no matching artwork found";
            } catch (Exception e) { Media.artStatus = "lookup failed: " + e.getMessage(); }
        }, "mqsqnskies-art");
        t.setDaemon(true);
        t.start();
        return null;
    }

    private static byte[] fetch(String title, String artist, String album) throws Exception {
        String url = "https://itunes.apple.com/search?media=music&entity=song&limit=25&term="
            + URLEncoder.encode(artist + " " + title, StandardCharsets.UTF_8);
        var res = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) return null;
        String art = null;
        for (JsonElement el : JsonParser.parseString(res.body()).getAsJsonObject().getAsJsonArray("results")) {
            JsonObject o = el.getAsJsonObject();
            if (!o.has("artworkUrl100") || !o.has("trackName") || !o.has("artistName")) continue;
            if (!LrcText.matches(title, artist, o.get("trackName").getAsString(), o.get("artistName").getAsString())) continue;
            boolean sameAlbum = o.has("collectionName") && LrcText.norm(album).equals(LrcText.norm(o.get("collectionName").getAsString()));
            if (art == null || sameAlbum) art = o.get("artworkUrl100").getAsString();
            if (sameAlbum) break;
        }
        if (art == null) return null;
        var img = HTTP.send(HttpRequest.newBuilder(URI.create(art.replace("100x100bb", "600x600bb"))).timeout(Duration.ofSeconds(10)).build(),
            HttpResponse.BodyHandlers.ofByteArray());
        return img.statusCode() == 200 ? img.body() : null;
    }
}
