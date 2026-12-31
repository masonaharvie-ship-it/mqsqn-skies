package dev.mqsqn.skies;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Dance playback for your own player. Nothing is sent to the server, so other players see nothing. */
public final class Emotes {
    static final class Settings {
        public float speed = 1;
        public boolean loop = true, sounds = true, particles = true, autoCamera = true;
        public Set<String> favorites = new LinkedHashSet<>();
        public List<String> recent = new ArrayList<>();
        public String[] slots = {"Twin Nem", "Camden Bop", "Babydoll", "Jenny", "Can I Ride", "Raindance", "Griddy", "Floss"};
    }

    private static final float BLEND = .25f;
    private static Dances.Dance dance, shown;
    private static float beat;
    private static float weight;
    private static float[] pose, from;
    private static float switched = 1;
    private static long last;
    private static int lastHalf = -1;
    private static CameraType camera;
    private static final KeyMapping[] SLOTS = new KeyMapping[8];
    static KeyMapping wheel, stop;

    static void init(KeyMapping.Category cat) {
        for (int i = 0; i < 8; i++) SLOTS[i] = key("dance" + (i + 1), cat);
        wheel = key("wheel", cat);
        stop = key("stopdance", cat);
        loadCustom();
    }

    private static KeyMapping key(String name, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mqsqnskies." + name,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
    }

    static String slotKey(int i) { return SLOTS[i].isUnbound() ? "unbound" : SLOTS[i].getTranslatedKeyMessage().getString(); }

    /** Extra dances from config/mqsqnskies_dances/*.json. A broken file is reported and skipped. */
    private static void loadCustom() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("mqsqnskies_dances");
        try {
            Files.createDirectories(dir);
            try (var files = Files.list(dir)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                    try {
                        JsonObject o = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                        Map<String, float[]> poses = new HashMap<>();
                        if (o.has("poses")) for (var e : o.getAsJsonObject("poses").entrySet())
                            poses.put(e.getKey(), Dances.parse(e.getValue().getAsString()));
                        Dances.Dance d = Dances.make(o.get("name").getAsString(),
                            o.has("category") ? o.get("category").getAsString() : "Meme", o.get("bpm").getAsFloat(),
                            o.has("bounce") ? o.get("bounce").getAsFloat() : 0, o.get("steps").getAsString(), poses);
                        if (find(d.name()) == null) Dances.ALL.add(d);
                    } catch (Exception e) { System.err.println("[mqsqnskies] bad dance " + file.getFileName() + ": " + e); }
                }
            }
        } catch (Exception e) { System.err.println("[mqsqnskies] cannot read dances: " + e); }
    }

    static Dances.Dance find(String name) {
        for (Dances.Dance d : Dances.ALL) if (d.name().equals(name)) return d;
        return null;
    }

    static String playing() { return dance == null ? null : dance.name(); }

    static void play(String name) {
        Minecraft mc = Minecraft.getInstance();
        Dances.Dance d = find(name);
        if (d == null || mc.player == null) return;
        Settings s = Config.get.dances;
        from = pose;
        switched = pose == null ? 1 : 0;
        dance = shown = d;
        beat = 0;
        lastHalf = -1;
        last = System.nanoTime();
        s.recent.remove(name);
        s.recent.add(0, name);
        while (s.recent.size() > 12) s.recent.remove(s.recent.size() - 1);
        if (s.autoCamera && camera == null && mc.options.getCameraType().isFirstPerson()) {
            camera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        Config.save();
    }

    static void stop() {
        if (dance == null) return;
        dance = null;
        if (camera != null) Minecraft.getInstance().options.setCameraType(camera);
        camera = null;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < 8; i++)
            while (SLOTS[i].consumeClick()) if (mc.screen == null && Config.get.dances.slots[i] != null) play(Config.get.dances.slots[i]);
        while (wheel.consumeClick()) if (mc.screen == null) mc.setScreen(new EmoteWheelScreen());
        while (stop.consumeClick()) stop();
        if (mc.player == null) { dance = shown = null; pose = null; weight = 0; camera = null; return; }
        if (dance == null) return;
        var o = mc.options;
        if (mc.player.hurtTime > 0 || !mc.player.isAlive() || mc.player.isPassenger() || mc.player.isSwimming()
                || mc.player.isFallFlying() || mc.screen == null && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown()
                || o.keyRight.isDown() || o.keyJump.isDown() || o.keyShift.isDown() || o.keyAttack.isDown() || o.keyUse.isDown()))
            stop();
    }

    /** Moves the clock on once per rendered frame and fires the beat effects. */
    private static void advance() {
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1.0e9f);
        if (dt < .001f) return; // the armour models ask again within the same frame
        last = now;
        Minecraft mc = Minecraft.getInstance();
        Settings s = Config.get.dances;
        if (mc.isPaused()) return;
        weight = Mth.clamp(weight + (dance != null ? dt : -dt) / BLEND, 0, 1);
        switched = Math.min(1, switched + dt / BLEND);
        if (dance == null) { if (weight == 0) { pose = null; shown = null; } return; }
        beat += dt * dance.bpm() / 60 * s.speed;
        float[] p = Dances.sample(dance, beat, s.loop);
        if (from != null && switched < 1)
            for (int c = 0; c < Dances.N; c++) p[c] = from[c] + (p[c] - from[c]) * switched;
        pose = p;
        int half = (int) (beat * 2);
        if (half != lastHalf && mc.level != null) {
            lastHalf = half;
            if (s.sounds) Sounds.play(half % 2 == 0 ? "deep_bass" : "soft_pop", .3f, 1);
            if (s.particles && half % 2 == 0) {
                double a = half * 1.3;
                mc.level.addParticle(half % 8 == 0 ? ParticleTypes.END_ROD : ParticleTypes.NOTE,
                    mc.player.getX() + Math.cos(a) * .8, mc.player.getY() + 1.4, mc.player.getZ() + Math.sin(a) * .8,
                    half % 8 == 0 ? 0 : (half % 24) / 24.0, 0, 0);
            }
        }
        if (!s.loop && beat >= dance.length()) stop();
    }

    /** Called after vanilla has posed any humanoid model (the player and the armour layers). */
    public static void apply(HumanoidModel<?> model, AvatarRenderState state) {
        var player = Minecraft.getInstance().player;
        if (player == null || state.id != player.getId() || shown == null) return;
        advance();
        if (pose == null || weight <= 0) return;
        blend(model, pose, weight * weight * (3 - 2 * weight));
    }

    static void blend(HumanoidModel<?> model, float[] p, float w) {
        float[][] t = Dances.parts(p);
        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        for (int i = 0; i < parts.length; i++) {
            ModelPart m = parts[i];
            m.x += (t[i][0] - m.x) * w;
            m.y += (t[i][1] - m.y) * w;
            m.z += (t[i][2] - m.z) * w;
            m.xRot = Mth.rotLerpRad(w, m.xRot, t[i][3]);
            m.yRot = Mth.rotLerpRad(w, m.yRot, t[i][4]);
            m.zRot = Mth.rotLerpRad(w, m.zRot, t[i][5]);
        }
        float spin = p[Dances.SPIN] % 360;
        if (spin > 180) spin -= 360;
        if (spin < -180) spin += 360;
        model.root().yRot = spin * Mth.DEG_TO_RAD * w;
    }
}
