package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import static dev.mqsqn.skies.Lyrics.*;

/**
 * Lays lyric words out on a patch of sky and animates them.
 * Positions are in degrees: x to the right of the patch centre, y above the horizon.
 */
final class LyricsSky {
    private static final float R = 40; // distance from the camera in blocks

    private static final class Word {
        Component text;
        int index, motion, color;
        float appear, hide, size, width; // seconds after the line starts; degrees
        float hx, hy, lx, ly;            // scattered home and place in the sentence
        float r1, r2, r3, r4, speed;
    }
    private static final class Pose { float x, y, s, a, roll; }
    private static final class Scene {
        final List<Word> words = new ArrayList<>();
        final List<float[]> said = new ArrayList<>(); // estimated start of each word, for karaoke
        String key;
        Look look;
        float yaw, length, age;
        long endedAt;
        float minY, maxY, halfW;
    }

    private static Scene current, previous;
    private static String guard = "";
    private static final long SAMPLE_START = System.nanoTime();
    private static final String[] SAMPLE = {"these are sample words", "drifting across your evening sky", "press play when you are ready"};

    static void render(Matrix4f view, MultiBufferSource.BufferSource buffers) {
        Lyrics.Settings s = Config.get.lyrics;
        if (!s.enabled) { current = previous = null; return; }

        String song, line;
        double age, length;
        int lineNo;
        double[] words = null;
        double start = 0;
        if (s.sample && s.look.fixed >= 0) {
            double t = ((System.nanoTime() - SAMPLE_START) / 1.0e9) % 30;
            List<LrcText.Line> demo = new ArrayList<>();
            for (int i = 0; i < 6; i++) demo.add(new LrcText.Line(i * 5, SAMPLE[i % SAMPLE.length], null));
            current = previous = null;
            FixedLyrics.render(view, buffers, s, demo, t, "sample");
            return;
        }
        if (s.sample) {
            double t = (System.nanoTime() - SAMPLE_START) / 1.0e9;
            lineNo = (int) (t / 5);
            song = "sample"; line = SAMPLE[lineNo % SAMPLE.length]; age = t % 5; length = 5;
        } else {
            Media.Track track = Media.track;
            if (track == null) { current = previous = null; return; }
            List<LrcText.Line> lines = Lrc.get(track).lines();
            if (s.look.fixed >= 0) { current = previous = null; FixedLyrics.render(view, buffers, s, lines, track.now() + s.offset, track.key()); return; }
            double pos = track.now() + s.offset;
            lineNo = -1;
            while (lineNo + 1 < lines.size() && lines.get(lineNo + 1).time() <= pos) lineNo++;
            if (lineNo < 0) { current = previous = null; return; }
            LrcText.Line l = lines.get(lineNo);
            double next = lineNo + 1 < lines.size() ? lines.get(lineNo + 1).time() : l.time() + 6;
            song = track.key(); line = l.text(); words = l.words(); start = l.time(); age = pos - l.time(); length = Math.max(.6, next - l.time());
        }

        // A different song or censor setting removes old words at once, so nothing uncensored can linger.
        String nowGuard = song + s.censor + s.threeStars;
        if (!nowGuard.equals(guard)) { current = previous = null; guard = nowGuard; }

        String key = lineNo + "|" + line.hashCode() + "|" + signature(s);
        if (current == null || !current.key.equals(key)) {
            if (current != null) { previous = current; previous.endedAt = System.nanoTime(); }
            current = build(s, song, line, lineNo, (float) length);
            current.key = key;
            if (words != null && words.length == current.said.size())
                for (int i = 0; i < words.length; i++) current.said.get(i)[0] = (float) (words[i] - start);
        }
        current.age = (float) age;

        if (previous != null) {
            float gone = (System.nanoTime() - previous.endedAt) / 1.0e9f;
            float fade = 1 - gone / Math.max(.05f, previous.look.fadeOut);
            if (fade <= 0) previous = null;
            else draw(view, buffers, previous, previous.age + gone, fade);
        }
        draw(view, buffers, current, current.age, 1);
        buffers.endBatch();
    }

    private static String signature(Lyrics.Settings s) {
        Look l = s.look;
        return "" + l.mode + l.font + l.color + l.maxWords + l.chaosTypes + l.minSize + l.maxSize + l.minDist + l.maxDist
            + l.scatter + l.spawn + l.randomness + l.randomMode + l.randomColors + l.randomSizes + l.randomSpeeds + l.calm
            + s.follow + s.yaw + s.width + s.low + s.high + s.newPositions;
    }

    private static Style style(int font) {
        if (font == 0) return Style.EMPTY;
        return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("mqsqnskies", font == 1 ? "ui" : "logo")));
    }

    private static float em(int font) { return font == 2 ? 17 : 8; } // the logo font is much bigger

    private static boolean sentence(int mode) {
        return mode == FULL || mode == KARAOKE || mode == REFLECTION || mode == WAVE;
    }

    private static Scene build(Lyrics.Settings s, String song, String raw, int lineNo, float length) {
        Scene sc = new Scene();
        Look l = Lyrics.copy(s.look);
        sc.look = l;
        sc.length = length;
        Minecraft mc = Minecraft.getInstance();
        sc.yaw = s.follow && mc.player != null ? mc.player.getYRot() + s.yaw : s.yaw;
        sc.halfW = s.width / 2;
        sc.minY = s.low;
        sc.maxY = Math.max(s.low + 8, s.high);

        // censor first: the uncensored text never reaches anything that draws
        String line = (s.censor ? Profanity.censor(raw, s.threeStars) : raw).strip();
        if (line.isEmpty()) return sc;
        String[] parts = line.split("\\s+");

        Random lineRnd = new Random(song.hashCode() * 31L + lineNo);
        Random place = s.newPositions ? new Random(lineRnd.nextLong()) : new Random(song.hashCode());
        int mode = l.randomMode ? lineRnd.nextInt(CHAOS + 1) : l.mode;
        l.mode = mode;

        int[] pool = l.calm ? new int[] {SCATTER, CLOUDS, POP, ANTIGRAVITY, FIREFLY, PENDULUM, AMBIENT, DRIFT}
                            : new int[] {ANTIGRAVITY, SPIN, METEOR, POP, FIREFLY, EXPLOSION, TELEPORT, GRAVITY, BURST, CLOUDS};
        int types = Math.max(2, Math.min(pool.length, l.chaosTypes));

        // word timings are estimated from word length: the provider only times whole lines
        int letters = 0;
        for (String p : parts) letters += p.length() + 2;
        float sing = Math.min(length * .85f, .2f + letters * .09f);
        float spoken = 0;

        Font font = mc.font;
        Style style = style(l.font);
        for (int i = 0; i < parts.length; i++) {
            Word w = new Word();
            w.index = i;
            w.text = Component.literal(parts[i]).withStyle(style);
            w.r1 = lineRnd.nextFloat(); w.r2 = lineRnd.nextFloat(); w.r3 = lineRnd.nextFloat(); w.r4 = lineRnd.nextFloat();
            w.size = l.randomSizes ? l.minSize + lineRnd.nextFloat() * Math.max(0, l.maxSize - l.minSize) : (l.minSize + l.maxSize) / 2;
            w.width = font.width(w.text) / em(l.font) * w.size;
            w.speed = l.randomSpeeds ? 1 + (w.r3 - .5f) * (.4f + l.randomness) : 1;
            w.color = l.randomColors ? java.awt.Color.HSBtoRGB(lineRnd.nextFloat(), .55f, 1f) & 0xFFFFFF : COLORS[Math.floorMod(l.color, COLORS.length)];
            w.motion = mode == CHAOS ? pool[lineRnd.nextInt(types)] : mode;
            float said = spoken / letters * sing;
            sc.said.add(new float[] {said});
            w.appear = sentence(mode) && mode != REFLECTION ? 0 : Math.min(length * .9f, said / Math.max(.1f, l.spawn));
            w.hide = Float.MAX_VALUE;
            spoken += parts[i].length() + 2;
            sc.words.add(w);
        }
        int max = Math.max(1, l.maxWords);
        if (!sentence(mode))
            for (int i = 0; i + max < sc.words.size(); i++) {
                Word w = sc.words.get(i);
                w.hide = Math.max(w.appear + .2f, sc.words.get(i + max).appear - l.fadeOut);
            }

        sentenceLayout(sc);
        if (mode == SPIRAL) spiral(sc, max);
        else if (!sentence(mode)) scatter(sc, place, max, s.newPositions);
        else for (Word w : sc.words) { w.hx = w.lx; w.hy = w.ly; }
        return sc;
    }

    /** Words in reading order, wrapped and centred. */
    private static void sentenceLayout(Scene sc) {
        List<List<Word>> rows = new ArrayList<>();
        List<Word> row = new ArrayList<>();
        float used = 0, tallest = sc.look.maxSize;
        for (Word w : sc.words) {
            float space = w.size * .5f;
            if (!row.isEmpty() && used + space + w.width > sc.halfW * 2) { rows.add(row); row = new ArrayList<>(); used = 0; }
            used += (row.isEmpty() ? 0 : space) + w.width;
            row.add(w);
        }
        if (!row.isEmpty()) rows.add(row);
        float mid = (sc.minY + sc.maxY) / 2;
        for (int r = 0; r < rows.size(); r++) {
            float total = -rows.get(r).get(0).size * .5f;
            for (Word w : rows.get(r)) total += w.width + w.size * .5f;
            float x = -total / 2;
            for (Word w : rows.get(r)) {
                w.lx = x + w.width / 2;
                w.ly = mid + ((rows.size() - 1) / 2f - r) * tallest * 1.5f;
                x += w.width + w.size * .5f;
            }
        }
    }

    private static void spiral(Scene sc, int max) {
        for (Word w : sc.words) {
            int slot = w.index % max;
            float k = (slot + 1f) / Math.min(max, sc.words.size());
            double a = slot * 1.9;
            w.hx = (float) Math.cos(a) * k * sc.halfW * (.4f + .6f * sc.look.scatter);
            w.hy = (sc.minY + sc.maxY) / 2 + (float) Math.sin(a) * k * (sc.maxY - sc.minY) / 2;
        }
    }

    /** Random placement that keeps words apart. Only words that can be on screen together are compared. */
    private static void scatter(Scene sc, Random rnd, int max, boolean fresh) {
        Look l = sc.look;
        float spread = .25f + .75f * l.scatter, mid = (sc.minY + sc.maxY) / 2;
        float halfW = sc.halfW * spread, halfH = (sc.maxY - sc.minY) / 2 * spread;
        float nominal = l.maxSize * 4;
        List<float[]> slots = new ArrayList<>();
        int count = fresh ? sc.words.size() : Math.min(max, sc.words.size());
        for (int i = 0; i < count; i++) {
            Word w = sc.words.get(i);
            float width = fresh ? w.width : nominal, height = (fresh ? w.size : l.maxSize) * 1.3f;
            float bestX = 0, bestY = mid, best = Float.MAX_VALUE;
            for (int attempt = 0; attempt < 120 && best > 0; attempt++) {
                float x = (rnd.nextFloat() * 2 - 1) * Math.max(0, halfW - width / 2);
                float y = mid + (rnd.nextFloat() * 2 - 1) * halfH;
                float penalty = 0, nearest = Float.MAX_VALUE;
                for (int j = Math.max(0, i - max + 1); j < i; j++) {
                    float[] o = slots.get(j);
                    float gx = Math.abs(x - o[0]) - (width + o[2]) / 2, gy = Math.abs(y - o[1]) - (height + o[3]) / 2;
                    float gap = Math.max(gx, gy);
                    if (gap < l.minDist) penalty += (l.minDist - gap) * 10;
                    nearest = Math.min(nearest, gap);
                }
                if (nearest != Float.MAX_VALUE && nearest > l.maxDist) penalty += nearest - l.maxDist;
                if (penalty < best) { best = penalty; bestX = x; bestY = y; }
            }
            slots.add(new float[] {bestX, bestY, width, height});
        }
        for (Word w : sc.words) {
            float[] o = slots.get(w.index % slots.size());
            w.hx = o[0]; w.hy = o[1];
            if (!fresh && w.width > nominal) { w.size *= nominal / w.width; w.width = nominal; }
        }
    }

    private static float sin(double v) { return (float) Math.sin(v); }
    private static float cos(double v) { return (float) Math.cos(v); }
    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }
    private static float out(float v) { float k = 1 - clamp(v); return 1 - k * k * k; }
    private static float hash(int a, int b) { float v = sin(a * 127.1 + b * 311.7) * 43758.55f; return v - (float) Math.floor(v); }
    private static float wrap(float v, float half) { float span = half * 2; return v + half - (float) Math.floor((v + half) / span) * span - half; }

    /** Where a word is at a moment of its line, or null if it is not visible. */
    private static Pose pose(Scene sc, Word w, float age) {
        if (age < w.appear) return null;
        Look l = sc.look;
        float real = age - w.appear;
        float t = real * l.speed * w.speed;
        float alpha = clamp(real / Math.max(.02f, l.fadeIn));
        if (age > w.hide) alpha *= 1 - (age - w.hide) / Math.max(.02f, l.fadeOut);
        if (alpha <= 0) return null;

        Pose p = new Pose();
        p.x = w.hx; p.y = w.hy; p.s = 1; p.a = alpha;
        float k = .5f + l.randomness, ph = w.r4 * 6.283f;
        float mid = (sc.minY + sc.maxY) / 2, halfH = (sc.maxY - sc.minY) / 2, halfW = sc.halfW;
        float left = Math.max(1, Math.min(w.hide, sc.length) - w.appear);
        int n = Math.min(sc.words.size(), Math.max(1, l.maxWords));
        float d = w.r2 * l.depth; // 0 near, 1 far

        switch (w.motion) {
            case SCATTER -> { p.x += sin(t * .6 + ph) * .7f * k; p.y += cos(t * .5 + ph) * .5f * k; }
            case RAIN -> { p.y += (7 - 14 * clamp(t / left)) * k; p.x += sin(t + ph) * .5f; }
            case ORBIT -> {
                float a = (w.index % n) * 6.283f / n + age * l.speed * .45f;
                float ring = w.index % 2 == 0 ? 1 : .7f;
                p.x = cos(a) * halfW * .75f * ring; p.y = mid + sin(a) * halfH * ring; p.s = 1 - .2f * sin(a);
            }
            case CONSTELLATION -> p.a *= .8f + .2f * sin(t * 2.5 + ph);
            case CLOUDS -> {
                p.x += (sin(t * .35 + ph) * 3.5f + t * .3f) * k; p.y += sin(t * .27 + ph * 2) * 1.8f * k;
                p.s = 1.05f + .05f * sin(t * .5 + ph);
            }
            case EXPLOSION -> {
                float e = out(t / 1.1f);
                p.x = w.hx * e * (1 + t * .04f); p.y = mid + (w.hy - mid) * e; p.s = .3f + .7f * e;
                p.a *= 1 - .65f * clamp((t - 1.5f) / left);
            }
            case DRIFT -> p.x += t * (1 + 3 * w.r1) - 4;
            case POP -> {
                float e = clamp(t / .4f) - 1;
                p.s = 1 + e * e * e * 2.7f + e * e * 1.7f;
                p.y += sin(t * 1.2 + ph) * .3f;
            }
            case SPIRAL -> {
                float a = age * l.speed * .3f, dy = w.hy - mid;
                float ratio = halfW / Math.max(1, halfH);
                p.x = w.hx * cos(a) - dy * sin(a) * ratio; p.y = mid + w.hx / ratio * sin(a) + dy * cos(a);
            }
            case AMBIENT -> {
                float c = t * .4f * (.7f + w.r1) + w.r2;
                int round = (int) c;
                p.a *= .15f + .85f * (float) Math.sqrt(Math.abs(sin(c * Math.PI)));
                p.x += (hash(w.index, round) - .5f) * 8 * k; p.y += (hash(round, w.index + 9) - .5f) * 5 * k + (c - round) * 1.5f;
            }
            case METEOR -> {
                float e = out(t / .9f);
                p.x += (1 - e) * 30 - t * .6f; p.y += (1 - e) * 17 - t * .35f;
                p.roll = (1 - e) * 29;
            }
            case GRAVITY -> {
                float f = Math.max(0, t - .5f);
                p.y += 3 - f * f * 2.2f; p.a *= 1 - clamp((f - 1.2f) / 1.5f); p.roll = f * (w.r1 - .5f) * 12;
            }
            case ANTIGRAVITY -> { p.y += -3 + t * (1 + 2.5f * w.r1); p.x += sin(t * 1.4 + ph) * .8f; }
            case STARFIELD -> {
                float grow = 1 + t * .035f * (1.2f - d);
                p.x *= grow; p.y = mid + (p.y - mid) * grow; p.a *= .75f + .25f * sin(t * 3 + ph);
            }
            case TELEPORT -> {
                float period = 1.3f + w.r1, c = t / period, f = c - (int) c;
                int jump = (int) c;
                if (jump > 0) { p.x = (hash(w.index, jump) * 2 - 1) * halfW * .8f; p.y = mid + (hash(jump, w.index + 3) * 2 - 1) * halfH; }
                float vis = clamp(Math.min(f, 1 - f) / .18f);
                p.a *= vis; p.s = .4f + .6f * vis;
            }
            case BURST -> { p.a *= clamp((t - .45f) / .4f); p.y += sin(t + ph) * .3f; }
            case MAGNETIC -> {
                float m = .5f - .5f * cos(age * l.speed * 1.7);
                m = m * m * (3 - 2 * m);
                p.x = w.hx + (w.lx - w.hx) * m; p.y = w.hy + (w.ly - w.hy) * m;
            }
            case CROSSWIND -> {
                float dir = w.index % 2 == 0 ? 1 : -1;
                p.x += dir * (t * (2 + 2 * w.r1) - 4); p.y += sin(t * 2 + ph) * .6f * k; p.roll = -dir * 5;
            }
            case STORM -> {
                float slant = (w.r2 - .5f) * .8f, fall = t * (7 + 8 * w.r1);
                p.y = wrap(w.hy - mid - fall, halfH + 4) + mid; p.x += (p.y - w.hy) * slant; p.roll = slant * 30;
                p.a *= clamp((halfH + 4 - Math.abs(p.y - mid)) / 3);
            }
            case FIREFLY -> {
                p.x += (sin(t * 1.7 + ph) + sin(t * .6 + ph * 3) * 1.4f) * k; p.y += (cos(t * 1.3 + ph) + sin(t * .9) * .6f) * k;
                float pulse = .5f + .5f * sin(t * 2.6 + ph);
                p.a *= .3f + .7f * pulse * pulse; p.s = .9f + .15f * pulse;
            }
            case KARAOKE -> {
                int now = sung(sc, age);
                p.a *= w.index <= now ? 1 : .4f;
                if (w.index == now) { p.s = 1.18f; p.y += .5f; }
            }
            case TUNNEL -> {
                float e = clamp(t / Math.max(2, left)), near = .15f + .95f * e;
                p.x *= near; p.y = mid + (p.y - mid) * near; p.s = .2f + 1.3f * e * e + .2f * e;
            }
            case WAVE -> {
                double a = p.x * .13 - age * l.speed * 3;
                p.y += sin(a) * 2.8f * k; p.roll = cos(a) * 9;
            }
            case PENDULUM -> {
                float a = sin(t * 2 + ph) * .45f * k, rope = 6;
                p.x += sin(a) * rope; p.y += rope - cos(a) * rope; p.roll = (float) Math.toDegrees(a);
            }
            case PARALLAX -> { p.x += (t - 2.5f) * (.6f + 6 * (1 - w.r2) * Math.max(.2f, l.depth)); }
            case PIXEL -> { p.a *= (float) Math.floor(clamp((t - .5f) / .5f) * 4) / 4; }
            case CIRCLE -> {
                float a = (w.index % n) * 6.283f / n + age * l.speed * .9f;
                float leave = clamp((age - sc.length * .65f) / (sc.length * .35f));
                float radius = halfH * (1 + leave * 1.8f);
                p.x = cos(a) * radius * 1.6f; p.y = mid + sin(a) * radius; p.a *= 1 - leave * .7f;
            }
            case FALLSTARS -> { p.x += 5 - t * 2.4f; p.y += 3.5f - t * 1.7f; p.roll = 12; p.a *= .8f + .2f * sin(t * 6 + ph); }
            case SPIN -> { float e = out(t / .8f); p.roll = (1 - e) * 360; p.s = .3f + .7f * e; }
            case ECHO, REFLECTION -> p.y += sin(t * .9 + ph) * .4f;
            default -> p.y += sin(t * .8) * .2f; // Full Line
        }

        if (w.motion == STARFIELD || w.motion == PARALLAX || w.motion == ECHO) { p.s *= 1.15f - .6f * d; p.a *= 1 - .45f * d; }
        float drift = age * l.speed * 1.5f;
        switch (l.direction) {
            case 1 -> p.y -= drift;
            case 2 -> p.y += drift;
            case 3 -> p.x -= drift * 1.5f;
            case 4 -> p.x += drift * 1.5f;
            default -> {}
        }
        p.roll += (w.r1 - .5f) * 2 * l.rotation;
        return p;
    }

    private static int sung(Scene sc, float age) {
        int i = 0;
        while (i + 1 < sc.said.size() && sc.said.get(i + 1)[0] <= age) i++;
        return i;
    }

    private static void draw(Matrix4f view, MultiBufferSource buffers, Scene sc, float age, float fade) {
        Look l = sc.look;
        Component dot = Component.literal(".");
        Component pixel = Component.literal("\u25aa");
        float[] last = null;
        for (Word w : sc.words) {
            Pose p = pose(sc, w, age);
            if (p == null) continue;
            float a = p.a * fade * l.opacity;
            float size = w.size * p.s;
            int color = w.color;
            if (w.motion == KARAOKE && w.index == sung(sc, age)) color = l.color == 4 ? 0x5CFFF0 : 0xFFD45A;
            if (w.motion == FIREFLY && !l.randomColors && l.color == 0) color = 0xF4FF8A;
            float real = age - w.appear;

            if (l.trail > 0 && (w.motion == METEOR || w.motion == FALLSTARS || w.motion == STORM)) {
                int steps = Math.round(l.trail * 6);
                for (int i = steps; i > 0; i--) {
                    Pose q = pose(sc, w, age - i * .06f);
                    if (q != null && Math.abs(q.y - p.y) < 15) // skip the jump when rain wraps round
                        text(view, buffers, sc, w.text, q.x, q.y, w.size * q.s, q.roll, color, a * .45f * (1 - i / (steps + 1f)), i * .03f, 1);
                }
            }
            if (w.motion == ECHO) {
                for (int i = 3; i > 0; i--)
                    text(view, buffers, sc, w.text, p.x + i * l.depth * 1.3f, p.y + i * l.depth * .9f, size * (1 - i * .08f),
                        p.roll, color, a * (.4f - i * .09f), i * .3f, 1);
            }
            if (w.motion == REFLECTION) { // a squashed, rippling water image under the word
                text(view, buffers, sc, w.text, p.x + sin(age * 3 + w.index) * .35f, p.y - size * 1.15f, size, -p.roll, color, a * .32f, .2f, .55f);
            }
            if (w.motion == BURST && real < 1) {
                float e = out(real);
                for (int i = 0; i < 16; i++) {
                    float ang = i * 2.4f, far = (1 - e) * (4 + hash(i, w.index) * 7);
                    text(view, buffers, sc, dot, p.x + (hash(w.index, i) - .5f) * w.width + cos(ang) * far,
                        p.y + sin(ang) * far, size, 0, color, (1 - real) * fade * l.opacity, 0, 1);
                }
            }
            if (w.motion == PIXEL && real < 1.1f) {
                float e = (float) Math.floor(out(real / .9f) * 8) / 8;
                for (int i = 0; i < 24; i++) {
                    float tx = p.x + ((i % 8) / 7f - .5f) * w.width, ty = p.y + ((i / 8) - 1) * size * .35f;
                    text(view, buffers, sc, pixel, tx + (hash(i, w.index) - .5f) * 14 * (1 - e), ty + (hash(w.index, i) - .5f) * 10 * (1 - e),
                        size * .7f, 0, color, clamp((1.1f - real) * 3) * fade * l.opacity, 0, 1);
                }
            }
            if (w.motion == CONSTELLATION) {
                if (last != null) for (int i = 2; i < 11; i++) {
                    float k = i / 12f;
                    text(view, buffers, sc, dot, last[0] + (p.x - last[0]) * k, last[1] + (p.y - last[1]) * k, 1.6f, 0, color, a * .45f, .1f, 1);
                }
                last = new float[] {p.x, p.y};
            }

            float glow = w.motion == FIREFLY ? Math.max(.7f, l.glow) : l.glow;
            if (glow > 0) {
                float o = size * .07f;
                for (int i = 0; i < 4; i++)
                    text(view, buffers, sc, w.text, p.x + (i == 0 ? o : i == 1 ? -o : 0), p.y + (i == 2 ? o : i == 3 ? -o : 0),
                        size, p.roll, color, a * glow * .35f, .15f, 1);
            }
            text(view, buffers, sc, w.text, p.x, p.y, size, p.roll, color, a, 0, 1);
        }
    }

    private static void text(Matrix4f view, MultiBufferSource buffers, Scene sc, Component c, float x, float y, float size,
                             float roll, int color, float alpha, float back, float squash) {
        int a = Math.round(clamp(alpha) * 255);
        if (a < 10 || size <= 0) return;
        float pitch = (float) Math.toRadians(Math.max(2, Math.min(85, y)));
        float yaw = (float) Math.toRadians(sc.yaw) + (float) Math.toRadians(x) / Math.max(.25f, cos(pitch));
        float unit = R * (float) Math.tan(Math.toRadians(size)) / em(sc.look.font); // blocks per font pixel
        Matrix4f m = new Matrix4f(view)
            .translate(-sin(yaw) * cos(pitch) * R, sin(pitch) * R, cos(yaw) * cos(pitch) * R)
            .rotateY(-yaw).rotateX(-pitch)
            .translate(0, 0, back)
            .rotateZ((float) Math.toRadians(roll))
            .scale(-unit, -unit * squash, unit);
        Font font = Minecraft.getInstance().font;
        font.drawInBatch(c, -font.width(c) / 2f, sc.look.font == 2 ? 0 : -4, a << 24 | color, false, m, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
    }
}
