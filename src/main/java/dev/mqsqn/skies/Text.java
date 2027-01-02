package dev.mqsqn.skies;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/** Menu text drawn at the exact physical pixel size, one screen pixel per texture pixel. */
final class Text {
    private static final float EM = 9, BASELINE = 7; // same metrics as font/ui.json
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static Font base;
    private static boolean failed;
    private static int count;

    private static final class Glyphs { Identifier id; int w, h, ascent; long used; }
    private static final LinkedHashMap<String, Glyphs> CACHE = new LinkedHashMap<>(256, .75f, true);

    static boolean ready() {
        if (base == null && !failed) {
            try (InputStream in = Text.class.getResourceAsStream("/assets/mqsqnskies/font/ui.ttf")) {
                base = Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (Throwable e) { failed = true; System.err.println("[mqsqnskies] sharp text unavailable: " + e); }
        }
        return !failed;
    }

    private static Font sized(String s, float size) {
        Font f = base.deriveFont(size);
        return f.canDisplayUpTo(s) < 0 ? f : new Font(Font.DIALOG, Font.PLAIN, 1).deriveFont(size); // other alphabets
    }

    static float width(String s) { return (float) sized(s, 100).getStringBounds(s, FRC).getWidth() * EM / 100; }

    static void draw(GuiGraphics g, String s, float x, float y, int color) {
        if (s.isEmpty() || (color >>> 24) == 0) return;
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        Matrix3x2f m = new Matrix3x2f(g.pose());
        float scale = (float) Math.hypot(m.m00(), m.m01());
        int size = Math.max(4, Math.min(160, Math.round(EM * scale * gui)));
        Glyphs t = glyphs(s, size);
        Vector2f p = m.transformPosition(x, y + BASELINE, new Vector2f());
        g.pose().pushMatrix();
        if (Ui.gliding) {
            g.pose().translate(x, y + BASELINE);
            g.pose().scale(1 / (scale * gui), 1 / (scale * gui));
            g.pose().translate(-2, -t.ascent);
        } else {
            g.pose().identity();
            g.pose().scale(1 / gui, 1 / gui);
            g.pose().translate(Math.round(p.x * gui) - 2, Math.round(p.y * gui) - t.ascent);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, t.id, 0, 0, 0f, 0f, t.w, t.h, t.w, t.h, Ui.faded(color));
        g.pose().popMatrix();
    }

    private static Glyphs glyphs(String s, int size) {
        String key = size + ":" + s;
        Glyphs t = CACHE.get(key);
        long now = System.currentTimeMillis();
        if (t != null) { t.used = now; return t; }
        Font f = sized(s, size);
        t = new Glyphs();
        t.used = now;
        t.ascent = Math.round(size * 1.1f);
        t.w = Math.max(1, (int) Math.ceil(f.getStringBounds(s, FRC).getWidth()) + 4);
        t.h = t.ascent + Math.round(size * .45f) + 2;
        BufferedImage img = new BufferedImage(t.w, t.h, BufferedImage.TYPE_INT_ARGB);
        var gfx = img.createGraphics();
        gfx.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        gfx.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        gfx.setFont(f);
        gfx.setColor(java.awt.Color.WHITE);
        gfx.drawString(s, 2, t.ascent);
        gfx.dispose();
        NativeImage ni = new NativeImage(t.w, t.h, true);
        for (int j = 0; j < t.h; j++)
            for (int i = 0; i < t.w; i++) ni.setPixel(i, j, img.getRGB(i, j) | 0x00FFFFFF);
        String name = "dynamic/text" + (count++);
        t.id = Identifier.fromNamespaceAndPath("mqsqnskies", name);
        Minecraft.getInstance().getTextureManager().register(t.id, new DynamicTexture(() -> name, ni));
        CACHE.put(key, t);
        if (CACHE.size() > 700) { // drop the least recently used, never one drawn this frame
            var it = CACHE.values().iterator();
            while (CACHE.size() > 600 && it.hasNext()) {
                Glyphs old = it.next();
                if (now - old.used < 2000) break;
                Minecraft.getInstance().getTextureManager().release(old.id);
                it.remove();
            }
        }
        return t;
    }
}
