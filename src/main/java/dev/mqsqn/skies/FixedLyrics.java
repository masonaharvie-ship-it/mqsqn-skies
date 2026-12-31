package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/** Lyrics that stay in one patch of sky. Nothing here is random. */
final class FixedLyrics {
    static final String[] MODES = {"Center Flow", "Fixed Stack", "Soft Fade Stack", "Crossfade", "Typewriter Center",
        "Karaoke Highlight", "Floating Center", "Single Line", "Double Line", "Triple Line", "Gentle Slide",
        "Vertical Scroll", "Pulse Text", "Minimal Cinema", "Cloud Caption"};
    static final String[] ALIGN = {"Left", "Center", "Right"};
    private static final float R = 40;
    private static String anchorKey = "";
    private static float anchorYaw;

    static void render(Matrix4f view, MultiBufferSource.BufferSource buffers, Lyrics.Settings s,
                       List<LrcText.Line> lines, double pos, String song) {
        int cur = -1;
        while (cur + 1 < lines.size() && lines.get(cur + 1).time() <= pos) cur++;
        if (cur < 0) return;
        Minecraft mc = Minecraft.getInstance();
        // the direction is taken once per song, so the words never jump as you look around
        String key = song + s.follow + s.yaw;
        if (!key.equals(anchorKey)) {
            anchorKey = key;
            anchorYaw = s.follow && mc.player != null ? mc.player.getYRot() + s.yaw : s.yaw;
        }
        Lyrics.Look l = s.look;
        int mode = Math.floorMod(l.fixed, MODES.length), max = Math.max(1, s.lines);
        LrcText.Line line = lines.get(cur);
        double next = cur + 1 < lines.size() ? lines.get(cur + 1).time() : line.time() + 6;
        float age = (float) (pos - line.time()), length = (float) Math.max(.6, next - line.time());
        float dur = Math.max(.02f, mode == 7 ? Math.min(.15f, s.transition) : mode == 13 ? s.transition * 2 : s.transition);
        float t = Math.min(1, age / dur), e = t * t * (3 - 2 * t);

        int before = 0, after = 0;
        switch (mode) {
            case 1, 2 -> before = max - 1;
            case 8 -> after = 1;
            case 9, 10 -> { before = 1; after = 1; }
            case 11 -> { before = (max - 1) / 2; after = max / 2; }
            case 14 -> before = 1;
            default -> {}
        }
        before = Math.min(before, max - 1);
        after = Math.min(after, max - 1 - before);

        float size = (l.minSize + l.maxSize) / 2 * (mode == 13 ? 1.35f : 1);
        float step = size * s.spacing;
        boolean slides = mode == 0 || mode == 2 || mode == 9 || mode == 10 || mode == 11;
        float shift = slides ? (1 - e) * Math.min(step, s.move) : 0;
        float time = (float) ((System.nanoTime() / 1.0e9) % 3600);
        float cx = s.fx, cy = s.fy;
        if (mode == 6) { cx += (float) Math.sin(time * .45) * s.move; cy += (float) Math.sin(time * .7) * s.move * .5f; }
        if (mode == 14) cx += (float) Math.sin(time * .2) * Math.min(1.5f, s.move);
        float baseAlpha = l.opacity * (mode == 14 ? .8f : 1);
        Style style = l.font == 0 ? Style.EMPTY : Style.EMPTY.withFont(new FontDescription.Resource(
            Identifier.fromNamespaceAndPath("mqsqnskies", l.font == 1 ? "ui" : "logo")));

        // the current line; lines before it stack above, lines after it below
        float pulse = mode == 12 ? 1 + .07f * (float) Math.sin(age * 4) : 1;
        float curSize = size * (mode == 9 ? 1.2f : 1) * pulse;
        List<String> rows = wrap(clean(s, line.text()), curSize, s.width, l.font, style);
        float top = cy - shift, bottom = top - rows.size() * step;
        String[] all = clean(s, line.text()).split("\\s+");
        int shownWords = all.length, lit = -1;
        if (mode == 4) {
            float sing = Math.min(length * .85f, .2f + clean(s, line.text()).length() * .09f);
            shownWords = 0;
            for (int i = 0; i < all.length; i++)
                if (line.words() != null && i < line.words().length ? line.words()[i] <= pos : age >= sing * i / all.length) shownWords = i + 1;
        }
        // word highlighting only with real word timings; otherwise the whole line is lit
        if (mode == 5 && line.words() != null)
            for (int i = 0; i < line.words().length; i++) if (line.words()[i] <= pos) lit = i;
        int color = Lyrics.COLORS[Math.floorMod(l.color, Lyrics.COLORS.length)];
        float glow = mode == 13 ? 0 : mode == 14 ? Math.max(.5f, l.glow) : l.glow;
        int word = 0;
        for (int i = 0; i < rows.size(); i++) {
            String row = rows.get(i);
            float y = top - i * step, a = baseAlpha * (mode == 7 ? 1 : .15f + .85f * e);
            float left = leftEdge(cx, s, width(row, curSize, l.font, style));
            if (mode == 4 || mode == 5 && lit >= 0) {
                float x = left;
                for (String w : row.split(" ")) {
                    float ww = width(w, curSize, l.font, style);
                    if (word < shownWords) {
                        boolean now = mode == 5 && word == lit;
                        put(view, buffers, w, x, y, curSize, l.font, style, now ? (l.color == 4 ? 0x5CFFF0 : 0xFFD45A) : color,
                            mode == 5 && word > lit ? a * .4f : a, glow);
                    }
                    x += ww + width(" ", curSize, l.font, style);
                    word++;
                }
            } else put(view, buffers, row, left, y, curSize, l.font, style, color, a, glow);
        }

        float above = top;
        for (int k = 1; k <= before; k++) {
            if (cur - k < 0) break;
            List<String> r = wrap(clean(s, lines.get(cur - k).text()), size, s.width, l.font, style);
            above += r.size() * step;
            float a = baseAlpha * s.prevOpacity * (mode == 2 ? 1 - (k - 1f) / max : 1);
            for (int i = 0; i < r.size(); i++)
                put(view, buffers, r.get(i), leftEdge(cx, s, width(r.get(i), size, l.font, style)), above - i * step, size,
                    l.font, style, color, a, 0);
        }
        for (int k = 1; k <= after && cur + k < lines.size(); k++) {
            List<String> r = wrap(clean(s, lines.get(cur + k).text()), size, s.width, l.font, style);
            for (int i = 0; i < r.size(); i++)
                put(view, buffers, r.get(i), leftEdge(cx, s, width(r.get(i), size, l.font, style)), bottom - i * step - (step - size) * .3f,
                    size, l.font, style, color, baseAlpha * s.nextOpacity, 0);
            bottom -= r.size() * step;
        }
        // the line that just ended fades out over the new one
        if (t < 1 && cur > 0 && (mode == 0 || mode == 3 || mode == 12 || mode == 13)) {
            List<String> r = wrap(clean(s, lines.get(cur - 1).text()), size, s.width, l.font, style);
            float rise = mode == 0 ? e * Math.min(step, s.move) : 0;
            for (int i = 0; i < r.size(); i++)
                put(view, buffers, r.get(i), leftEdge(cx, s, width(r.get(i), size, l.font, style)), cy - i * step + rise, size,
                    l.font, style, color, baseAlpha * (1 - e), 0);
        }
        buffers.endBatch();
    }

    private static String clean(Lyrics.Settings s, String text) {
        return (s.censor ? Profanity.censor(text, s.threeStars) : text).strip();
    }

    private static float leftEdge(float cx, Lyrics.Settings s, float w) {
        return s.align == 0 ? cx - s.width / 2 : s.align == 2 ? cx + s.width / 2 - w : cx - w / 2;
    }

    private static float em(int font) { return font == 2 ? 17 : 8; }

    private static float width(String text, float size, int font, Style style) {
        return Minecraft.getInstance().font.width(Component.literal(text).withStyle(style)) / em(font) * size;
    }

    private static List<String> wrap(String text, float size, float max, int font, Style style) {
        List<String> rows = new ArrayList<>();
        String row = "";
        for (String w : text.split("\\s+")) {
            String next = row.isEmpty() ? w : row + " " + w;
            if (!row.isEmpty() && width(next, size, font, style) > max) { rows.add(row); row = w; }
            else row = next;
        }
        if (!row.isEmpty()) rows.add(row);
        return rows;
    }

    private static void put(Matrix4f view, MultiBufferSource buffers, String text, float left, float y, float size, int font,
                            Style style, int color, float alpha, float glow) {
        Component c = Component.literal(text).withStyle(style);
        float x = left + width(text, size, font, style) / 2;
        if (glow > 0) {
            float o = size * .07f;
            for (int i = 0; i < 4; i++)
                one(view, buffers, c, x + (i == 0 ? o : i == 1 ? -o : 0), y + (i == 2 ? o : i == 3 ? -o : 0), size, font, color, alpha * glow * .3f, .15f);
        }
        one(view, buffers, c, x, y, size, font, color, alpha, 0);
    }

    private static void one(Matrix4f view, MultiBufferSource buffers, Component c, float x, float y, float size, int fontId,
                            int color, float alpha, float back) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        if (a < 10) return;
        float pitch = (float) Math.toRadians(Math.max(2, Math.min(85, y)));
        float yaw = (float) Math.toRadians(anchorYaw) + (float) Math.toRadians(x) / Math.max(.25f, (float) Math.cos(pitch));
        float unit = R * (float) Math.tan(Math.toRadians(size)) / em(fontId);
        Matrix4f m = new Matrix4f(view)
            .translate((float) (-Math.sin(yaw) * Math.cos(pitch)) * R, (float) Math.sin(pitch) * R, (float) (Math.cos(yaw) * Math.cos(pitch)) * R)
            .rotateY(-yaw).rotateX(-pitch).translate(0, 0, back).scale(-unit, -unit, unit);
        Font font = Minecraft.getInstance().font;
        font.drawInBatch(c, -font.width(c) / 2f, fontId == 2 ? 0 : -4, a << 24 | color, false, m, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
    }
}
