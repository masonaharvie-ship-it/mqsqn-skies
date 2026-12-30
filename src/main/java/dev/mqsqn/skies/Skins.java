package dev.mqsqn.skies;

import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;

/** 8x8 faces from Mojang's servers, fetched off the game thread and cached. */
final class Skins {
    private static final Map<String, int[]> CACHE = new ConcurrentHashMap<>();
    private static final int[] NONE = new int[0];
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** 64 ARGB pixels, or an empty array while loading or if unavailable. */
    static int[] face(String name) {
        int[] f = CACHE.get(name);
        if (f != null) return f;
        CACHE.put(name, NONE);
        CompletableFuture.runAsync(() -> {
            try {
                String id = json("https://api.mojang.com/users/profiles/minecraft/" + name).get("id").getAsString();
                String b64 = json("https://sessionserver.mojang.com/session/minecraft/profile/" + id)
                    .getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
                String url = JsonParser.parseString(new String(Base64.getDecoder().decode(b64))).getAsJsonObject()
                    .getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString().replace("http://", "https://");
                var img = ImageIO.read(new ByteArrayInputStream(get(url)));
                int[] out = new int[64];
                for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
                    int hat = img.getRGB(40 + x, 8 + y);
                    out[y * 8 + x] = (hat >>> 24) > 127 ? hat : img.getRGB(8 + x, 8 + y) | 0xFF000000;
                }
                CACHE.put(name, out);
            } catch (Exception e) { System.err.println("[mqsqnskies] no skin for " + name + ": " + e); }
        });
        return NONE;
    }

    private static byte[] get(String url) throws Exception {
        var res = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
        return res.body();
    }
    private static com.google.gson.JsonObject json(String url) throws Exception {
        return JsonParser.parseString(new String(get(url))).getAsJsonObject();
    }
}
