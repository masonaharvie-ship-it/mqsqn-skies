package dev.mqsqn.skies;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** The floating music card. */
final class NowPlaying {
    static final String[] STYLES = {"Glass", "Minimal", "Neon", "Floating", "Compact", "Cinematic"};
    static final String[] ANIMS = {"Smooth Fade", "Slide Left", "Slide Right", "Slide Up", "Zoom In", "Float In", "Blur Reveal", "Bounce In", "Glitch In", "Smooth Scale"};
    static final String[] ANCHORS = {"Top left", "Top", "Top right", "Left", "Right", "Bottom left", "Bottom", "Bottom right", "Custom"};
    static final String[] FONTS = {"Minecraft", "Poppins"};
    static final String[] GLOW_MODES = {"Automatic", "Theme", "Custom", "Rainbow", "Off"};
    static final float MIN_SCALE = .5f, MAX_SCALE = 2.5f;

    static final class Card {
        public boolean enabled, art = true, title = true, artist = true, album, icon = true, progress = true,
            controls = true, remaining = true, cropArt = true;
        public int style = 0, anchor = 0, anim = 0, font = 1, borderColor = 8, barColor = 0;
        public float x = .5f, y = .1f, width = 250, height = 90, scale = 1, opacity = .5f, frost = .4f, radius = 16,
            border = 1, glow = .35f, titleSize = 1.15f, artistSize = 1, artSize = 72, bar = 3,
            duration = .5f, speed = 1, intensity = 1,
            artGlow = 1, artGlowRadius = 9, artGlowOpacity = .8f;
        public int artGlowMode = 0, artGlowColor = 0xB06CFF;
        public boolean artGlowAnim = true, albumTheme = true, floating = false;
        public float floatIntensity = 1, floatSpeed = 1, floatY = 4, floatX = 1.5f, floatTilt = .6f, floatSmooth = 1;
    }

    /** Styles are starting points: they set the sliders, which stay editable. */
    static void style(Card c, int s) {
        c.style = s;
        c.width = new float[] {250, 170, 250, 250, 165, 310}[s];
        c.height = new float[] {90, 44, 90, 90, 36, 130}[s];
        c.artSize = new float[] {72, 32, 72, 72, 28, 112}[s];
        c.opacity = new float[] {.5f, .3f, .75f, .65f, .55f, .6f}[s];
        c.frost = new float[] {.4f, 0, .1f, .2f, .2f, .5f}[s];
        c.radius = new float[] {16, 8, 14, 18, 8, 20}[s];
        c.border = new float[] {1, 0, 1.8f, .5f, .7f, .8f}[s];
        c.glow = new float[] {.35f, 0, 1, 0, .2f, .5f}[s];
        c.titleSize = new float[] {1.15f, 1, 1.15f, 1.15f, 1, 1.45f}[s];
        c.artistSize = new float[] {1, .9f, 1, 1, .9f, 1.1f}[s];
        c.bar = new float[] {3, 2, 3, 3, 2, 3}[s];
        c.borderColor = s == 2 ? 6 : 8;
        c.controls = s != 1 && s != 4;
        c.progress = s != 1;
        c.remaining = s != 1 && s != 4;
        c.album = s == 5;
    }

    private static float shown;
    private static long lastFrame = System.nanoTime(), changedAt;
    private static String key = "", title = "", artist = "", album = "", oldTitle = "", oldArtist = "";
    private static Media.Track last;
    private static Identifier cover, oldCover;
    private static String coverFor = "", oldCoverKey = "", baked = "";
    private static long coverAt;
    private static int textureCount;
    private static int coverColor = 0xC9A8F5, coverColor2 = 0xE0C8FF, bakedVersion = -1;
    private static long paletteAt = System.nanoTime(), songAt = System.currentTimeMillis(), floatAt = System.nanoTime();
    private static final float[] pal = {201, 168, 245, 224, 200, 255};
    private static double phase;
    private static float floatAmount;
    private static String wanted = "";
    private static long wantedSince, glowAt = System.nanoTime();
    private static final float[] glowNow = {201, 168, 245};
    private static Identifier userLogo;
    private static boolean logoChecked;

    /** HUD entry point. */
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Card c = Config.get.card;
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        Media.Track t = Media.track;
        follow(t);
        float target = c.enabled && t != null ? 1 : 0;
        float step = dt / Math.max(.05f, c.duration / Math.max(.1f, c.speed));
        shown = target > shown ? Math.min(target, shown + step) : Math.max(target, shown - step);
        if (shown <= 0 || last == null || mc.options.hideGui || mc.screen instanceof SkiesScreen || mc.screen instanceof CardPlaceScreen) return;

        float[] p = position(g, c);
        animated(g, c, p[0], p[1], c.scale, shown);
    }

    /** {x, y, width, height} on screen, always inside it. */
    private static float[] position(GuiGraphics g, Card c) {
        float w = c.width * c.scale, h = height(c) * c.scale, sw = g.guiWidth(), sh = g.guiHeight();
        float x, y;
        if (c.anchor == 8) { x = c.x * (sw - w); y = c.y * (sh - h); }
        else {
            int col = new int[] {0, 1, 2, 0, 2, 0, 1, 2}[c.anchor], row = new int[] {0, 0, 0, 1, 1, 2, 2, 2}[c.anchor];
            x = col == 0 ? 10 : col == 1 ? (sw - w) / 2 : sw - w - 10;
            y = row == 0 ? 10 : row == 1 ? (sh - h) / 2 : sh - h - 10;
        }
        return new float[] {Math.max(0, Math.min(sw - w, x)), Math.max(0, Math.min(sh - h, y)), w, h};
    }

    /** Draws the card for the placement screen, with a sample song if nothing is playing. */
    static float[] place(GuiGraphics g) {
        Card c = Config.get.card;
        follow(Media.track);
        if (last == null) {
            last = new Media.Track("Song title", "Artist", "Album", 42, 180, false, System.nanoTime());
            title = last.title(); artist = last.artist(); album = last.album(); key = last.key();
        }
        float[] p = position(g, c);
        float old = Ui.pixelScale;
        Ui.pixelScale = old * c.scale;
        g.pose().pushMatrix();
        g.pose().translate(p[0], p[1]);
        g.pose().scale(c.scale, c.scale);
        card(g, c, 1);
        g.pose().popMatrix();
        Ui.pixelScale = old;
        return p;
    }

    private static void animated(GuiGraphics g, Card c, float x, float y, float scale, float v) {
        float e = 1 - (1 - v) * (1 - v) * (1 - v), away = 1 - e, k = c.intensity;
        float a = e, dx = 0, dy = 0, s = 1;
        switch (c.anim) {
            case 1 -> dx = away * 80 * k;
            case 2 -> dx = -away * 80 * k;
            case 3 -> dy = away * 50 * k;
            case 4 -> s = 1 - away * .6f * k;
            case 5 -> { dy = -away * 34 * k; dx = (float) Math.sin(e * 6.283) * 7 * away * k; }
            case 6 -> { s = 1 + away * .06f * k; a = e * e; }
            case 7 -> { float b = v - 1; float over = 1 + b * b * b * 2.7f + b * b * 1.7f; s = 1 - (1 - over) * .5f * k; a = Math.min(1, v * 3); }
            case 8 -> {
                long tick = System.currentTimeMillis() / 45;
                if (v < 1) { dx = (float) Math.sin(tick * 91.7) * 22 * away * k; dy = (float) Math.sin(tick * 47.3) * 4 * away * k; a = e * (tick % 3 == 0 ? .5f : 1); }
            }
            case 9 -> { e = v * v * (3 - 2 * v); a = e; s = 1 - (1 - e) * .15f * k; }
            default -> {}
        }
        float w = c.width, h = height(c);
        float[] bob = drift(c);
        float left = Math.max(0, Math.min(g.guiWidth() - w * scale, x + bob[0])) - x, top = Math.max(0, Math.min(g.guiHeight() - h * scale, y + bob[1])) - y;
        dx += left;
        dy += top;
        g.pose().pushMatrix();
        g.pose().translate(x + dx + w * scale / 2, y + dy + h * scale / 2);
        g.pose().rotate((float) Math.toRadians(bob[2]));
        g.pose().scale(scale * s, scale * s);
        Ui.gliding = floatAmount > .001f;
        g.pose().translate(-w / 2, -h / 2);
        Ui.pixelScale = scale * s * (float) Minecraft.getInstance().getWindow().getGuiScale();
        if (c.anim == 6 && v < 1) // soft doubled edges that pull into focus
            for (int i = -1; i <= 1; i += 2)
                for (int j = -1; j <= 1; j += 2)
                    Ui.fill(g, i * away * 9 * k, j * away * 6 * k, w, h, c.radius, tint(0x2A1650, a * .2f));
        Ui.moving = v < 1;
        card(g, c, a);
        Ui.moving = false;
        Ui.gliding = false;
        g.pose().popMatrix();
    }

    /** Floating offset {x, y, degrees}. The phase accumulates, so changing speed never jumps. */
    private static float[] drift(Card c) {
        long now = System.nanoTime();
        float dt = (float) Math.min(.1, (now - floatAt) / 1.0e9);
        floatAt = now;
        phase += dt * c.floatSpeed * 1.4;
        floatAmount += ((c.floating ? 1 : 0) - floatAmount) * (1 - (float) Math.exp(-dt * 3)); // ease in and out
        float k = floatAmount * c.floatIntensity, rough = (1 - c.floatSmooth) * .35f;
        float vy = (float) (Math.sin(phase) + rough * Math.sin(phase * 2.7));
        float vx = (float) (Math.sin(phase * .53 + 1.3) + rough * Math.sin(phase * 2.1));
        return new float[] {vx * c.floatX * k, vy * c.floatY * k, (float) Math.sin(phase * .71) * c.floatTilt * k};
    }

    /** Eases the two album colours towards their targets and builds the card palette from them. */
    private static ArtColor.Palette palette() {
        boolean ready = coverFor.equals(key);
        // hold the last colours while the new cover loads; fall back to the menu theme if it never does
        boolean none = !ready && System.currentTimeMillis() - songAt > 6000;
        int theme = Themes.ALL[SkiesScreen.current()].accent();
        int[] target = ready ? new int[] {coverColor, coverColor2} : none ? new int[] {theme, theme} : null;
        long now = System.nanoTime();
        float k = 1 - (float) Math.exp(-Math.min(.1, (now - paletteAt) / 1.0e9) * 4);
        paletteAt = now;
        if (target != null) for (int i = 0; i < 6; i++) pal[i] += ((target[i / 3] >> (16 - i % 3 * 8) & 255) - pal[i]) * k;
        return ArtColor.palette(Math.round(pal[0]) << 16 | Math.round(pal[1]) << 8 | Math.round(pal[2]),
            Math.round(pal[3]) << 16 | Math.round(pal[4]) << 8 | Math.round(pal[5]));
    }

    private static int tint(int rgb, float a) { return Math.round(Math.max(0, Math.min(1, a)) * 255) << 24 | (rgb & 0xFFFFFF); }

    static float height(Card c) {
        float text = (c.title ? 10 * c.titleSize : 0) + (c.artist ? 10 * c.artistSize : 0) + (c.album ? 10 : 0)
            + (c.progress ? c.bar + 15 : 0) + (c.controls ? 24 : 0);
        return Math.max(c.height, text + 12);
    }

    /** Notices song changes and new artwork. */
    private static void follow(Media.Track t) {
        if (t != null) {
            if (!t.key().equals(key)) {
                oldTitle = title; oldArtist = artist;
                key = t.key();
                changedAt = System.currentTimeMillis();
                songAt = changedAt;
            }
            last = t;
            boolean censor = Config.get.lyrics.censor, three = Config.get.lyrics.threeStars;
            title = censor ? Profanity.censor(t.title(), three) : t.title();
            artist = censor ? Profanity.censor(t.artist(), three) : t.artist();
            album = censor ? Profanity.censor(t.album(), three) : t.album();
        }
        Card c = Config.get.card;
        int px = artPixels(c);
        String want = Media.artVersion + " " + c.cropArt + " " + Math.round(c.radius) + " " + px;
        if (!want.equals(wanted)) { wanted = want; wantedSince = System.currentTimeMillis(); }
        if (Media.art != null && !want.equals(baked)
                && (Media.artVersion != bakedVersion || System.currentTimeMillis() - wantedSince > 200)) {
            baked = want;
            bakedVersion = Media.artVersion;
            Identifier next = bake(Media.art, c);
            if (next != null) {
                if (!Media.artKey.equals(coverFor)) {
                    release(oldCover);
                    oldCover = cover; oldCoverKey = coverFor;
                    coverAt = System.currentTimeMillis();
                } else release(cover);
                cover = next; coverFor = Media.artKey;
            }
        }
    }

    private static void release(Identifier id) {
        if (id != null) Minecraft.getInstance().getTextureManager().release(id);
    }

    private static Identifier upload(BufferedImage img, String name) throws Exception {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        NativeImage ni = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
        Identifier id = Identifier.fromNamespaceAndPath("mqsqnskies", "dynamic/" + name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> name, ni));
        return id;
    }

    /** Artwork size in screen pixels, so the texture is drawn close to one to one. */
    private static int artPixels(Card c) {
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        return Math.max(32, Math.min(1024, Math.round(Math.min(c.artSize, height(c) - 8) * c.scale * gui)));
    }

    /** Corner radius as a fraction of the artwork's width. */
    private static float corner(Card c) { return Math.min(.5f, c.radius * .65f / Math.max(8, c.artSize)); }

    /** High quality resize: halve repeatedly, then one bicubic step. */
    private static BufferedImage scaled(BufferedImage src, int size) {
        BufferedImage img = src;
        int w = src.getWidth();
        while (w / 2 >= size) { w /= 2; img = draw(img, w, RenderingHints.VALUE_INTERPOLATION_BILINEAR); }
        return draw(img, size, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    private static BufferedImage draw(BufferedImage src, int size, Object hint) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        var gfx = out.createGraphics();
        gfx.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
        gfx.drawImage(src, 0, 0, size, size, null);
        gfx.dispose();
        return out;
    }

    private static void artGlow(GuiGraphics g, Card c, ArtColor.Palette p, float x, float y, float size, float a) {
        if (c.artGlowMode == 4) return;
        int target = switch (c.artGlowMode) {
            case 1 -> Themes.ALL[SkiesScreen.current()].accent();
            case 2 -> c.artGlowColor;
            case 3 -> java.awt.Color.HSBtoRGB((float) ((System.nanoTime() / 1.0e9) % 10) / 10, .7f, 1) & 0xFFFFFF;
            // until this song's cover is here, use the theme rather than the last album's colour
            default -> p != null ? p.primary() : coverFor.equals(key) ? coverColor : Themes.ALL[SkiesScreen.current()].accent();
        };
        long now = System.nanoTime();
        float k = 1 - (float) Math.exp(-Math.min(.1, (now - glowAt) / 1.0e9) * 5);
        glowAt = now;
        for (int i = 0; i < 3; i++) glowNow[i] += ((target >> (16 - i * 8) & 255) - glowNow[i]) * k;
        int rgb = Math.round(glowNow[0]) << 16 | Math.round(glowNow[1]) << 8 | Math.round(glowNow[2]);
        float pulse = c.artGlowAnim ? .85f + .15f * (float) Math.sin(now / 6.0e8) : 1;
        float strength = a * c.artGlowOpacity * c.artGlow * pulse, round = corner(c) * size;
        Ui.halo(g, x, y, size, size, round, c.artGlowRadius, tint(rgb, strength));
        if (c.artGlow > 1) Ui.halo(g, x, y, size, size, round, c.artGlowRadius * .5f, tint(rgb, strength - a * c.artGlowOpacity));
    }

    private static Identifier bake(byte[] bytes, Card c) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) { Media.artStatus = "unreadable image format"; return null; }
            int sx = 0, sw = src.getWidth(), sh = src.getHeight();
            // Spotify's Windows thumbnail frames the cover with a branded strip
            if (c.cropArt && sw == 300 && sh == 300) { sx = 33; sw = 234; sh = 234; }
            int size = artPixels(c);
            BufferedImage cut = src.getSubimage(sx, 0, Math.min(sw, src.getWidth() - sx), Math.min(sh, src.getHeight()));
            int[] sample = new int[48 * 48];
            scaled(cut, 48).getRGB(0, 0, 48, 48, sample, 0, 48);
            int[] two = ArtColor.two(sample);
            coverColor = two[0];
            coverColor2 = two[1];
            BufferedImage out = scaled(cut, size);
            float r = corner(c) * size;
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++) {
                    float qx = Math.max(0, Math.max(r - x - .5f, x + .5f - (size - r)));
                    float qy = Math.max(0, Math.max(r - y - .5f, y + .5f - (size - r)));
                    if (qx <= 0 || qy <= 0) continue;
                    float cover = Math.max(0, Math.min(1, r - (float) Math.sqrt(qx * qx + qy * qy) + .5f)); // smooth corner
                    int argb = out.getRGB(x, y);
                    out.setRGB(x, y, Math.round((argb >>> 24) * cover) << 24 | (argb & 0xFFFFFF));
                }
            Identifier id = upload(out, "cover" + (textureCount++));
            Media.artStatus = "loaded " + src.getWidth() + "x" + src.getHeight();
            return id;
        } catch (Exception e) {
            Media.artStatus = "failed: " + e.getMessage();
            return null;
        }
    }

    private static void image(GuiGraphics g, Identifier id, float x, float y, float size, int tex, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / tex, size / tex);
        g.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, tex, tex, tex, tex, color);
        g.pose().popMatrix();
    }

    private static Component styled(Card c, String s) {
        var comp = Component.literal(s);
        return c.font == 0 ? comp : comp.withStyle(Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("mqsqnskies", "ui"))));
    }

    private static float textWidth(Card c, String s) {
        return c.font == 0 ? Minecraft.getInstance().font.width(s) : Ui.width(s);
    }

    private static void text(GuiGraphics g, Card c, String s, float x, float y, float size, float max, int color) {
        if ((color >>> 24) < 8) return;
        if (textWidth(c, s) * size > max) {
            while (!s.isEmpty() && textWidth(c, s + "...") * size > max) s = s.substring(0, s.length() - 1);
            s += "...";
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        if (c.font == 0) g.drawString(Minecraft.getInstance().font, styled(c, s), 0, 0, color, false);
        else Ui.text(g, s, 0, 0, color);
        g.pose().popMatrix();
    }

    private static String time(double sec) {
        int s = (int) Math.max(0, sec);
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    /** Draws the card with its top left at 0,0. */
    private static void card(GuiGraphics g, Card c, float a) {
        float w = c.width, h = height(c), r = c.radius;
        ArtColor.Palette p = c.albumTheme ? palette() : null;
        int edge = p != null ? p.primary() : Lyrics.COLORS[c.borderColor];
        int sub = p != null ? p.subtext() : 0xD9C2FF;
        if (c.glow > 0) { // ambient light only, no drop shadow
            float pulse = c.style == 2 ? .8f + .2f * (float) Math.sin(System.nanoTime() / 4.0e8) : 1;
            Ui.glow(g, 0, 0, w, h, r, tint(edge, a * c.glow * pulse * (c.style == 2 ? 1 : .55f)));
        }
        Ui.fill(g, 0, 0, w, h, r, tint(p != null ? p.background() : c.style == 2 ? 0x0B0618 : 0x1A1240, a * (p != null ? Math.max(c.opacity, .55f) : c.opacity)));
        if (c.frost > 0) { // milky layers stand in for background blur
            Ui.fill(g, 0, 0, w, h, r, tint(p != null ? p.frost() : 0x9C8CE0, a * c.frost * (p != null ? .1f : .16f)));
            Ui.fill(g, 2, 2, w - 4, h * .45f, Math.max(0, r - 2), tint(0xFFFFFF, a * c.frost * .07f));
        }
        if (c.border > 0) for (float i = 0; i < c.border; i += 1)
            Ui.outline(g, i, i, w - i * 2, h - i * 2, Math.max(0, r - i), tint(edge, a * .85f * Math.min(1, c.border - i)));

        float art = c.art ? Math.min(c.artSize, h - 8) : 0;
        float pad = c.art ? (h - art) / 2 : 10;
        float change = Math.min(1, (System.currentTimeMillis() - changedAt) / 450f);
        if (c.art) {
            artGlow(g, c, p, pad, pad, art, a);
            float in = coverFor.equals(key) ? Math.min(1, (System.currentTimeMillis() - coverAt) / 450f) : 0;
            Ui.fill(g, pad, pad, art, art, r * .65f, tint(p != null ? p.background() : 0x2C1C55, a));
            if (in < 1) Art.icon(g, "sounds", pad + art / 2, pad + art / 2, art * .4f, tint(0xC9A8F5, a * (1 - in)));
            // the previous cover stays underneath while the new one fades in
            if (in > 0 && in < 1 && oldCover != null && !oldCoverKey.equals(key)) image(g, oldCover, pad, pad, art, 256, tint(0xFFFFFF, a * (1 - in)));
            if (cover != null && in > 0) image(g, cover, pad, pad, art, 256, tint(0xFFFFFF, a * in));
        }
        float tx = c.art ? pad + art + 10 : 12, tw = w - tx - 10;
        float iconRoom = c.icon ? 20 : 0;
        float textH = (c.title ? 10 * c.titleSize : 0) + (c.artist ? 10 * c.artistSize : 0) + (c.album ? 10 : 0);
        float total = textH + (c.progress ? c.bar + 15 : 0) + (c.controls ? 22 : 0);
        float y = (h - total) / 2 + 1;

        if (change < 1 && !oldTitle.isEmpty()) { // old words slide up and out
            float out = y - change * 8;
            if (c.title) { text(g, c, oldTitle, tx, out, c.titleSize, tw - iconRoom, tint(0xFFFFFF, a * (1 - change))); out += 10 * c.titleSize; }
            if (c.artist) text(g, c, oldArtist, tx, out, c.artistSize, tw, tint(sub, a * (1 - change)));
        }
        float rise = (1 - change) * 8, na = a * change;
        if (c.title) { text(g, c, title, tx, y + rise, c.titleSize, tw - iconRoom, tint(0xFFFFFF, na)); y += 10 * c.titleSize; }
        if (c.artist) { text(g, c, artist, tx, y + rise, c.artistSize, tw, tint(sub, na)); y += 10 * c.artistSize; }
        if (c.album) { text(g, c, album, tx, y + rise, .85f, tw, tint(p != null ? p.subtext() : 0xA08CC0, na * (p != null ? .7f : 1))); y += 10; }

        double pos = last.now(), dur = last.duration();
        if (c.progress) {
            y += 3;
            float f = dur > 0 ? (float) Math.min(1, pos / dur) : 0;
            int bar = p != null ? p.primary() : Lyrics.COLORS[c.barColor];
            Ui.fill(g, tx, y, tw, c.bar, c.bar / 2, tint(p != null ? p.track() : 0x8C7CC8, a * .45f));
            if (f > 0) Ui.fill(g, tx, y, Math.max(c.bar, tw * f), c.bar, c.bar / 2, tint(bar, a));
            float dot = c.bar + 3;
            Ui.fill(g, tx + tw * f - dot / 2, y + c.bar / 2 - dot / 2, dot, dot, dot / 2, tint(p != null ? p.secondary() : bar, a));
            y += c.bar + 3;
            text(g, c, time(pos), tx, y, .75f, 60, tint(sub, a));
            if (dur > 0) {
                String end = c.remaining ? "-" + time(dur - pos) : time(dur);
                float ew = textWidth(c, end) * .75f;
                text(g, c, end, tx + tw - ew, y, .75f, 60, tint(sub, a));
            }
            y += 9;
        }
        if (c.controls) controls(g, c, p, tx, y + 11, tw, a);
        if (c.icon) badge(g, w - 17, 14, 16, a);
    }

    // ---- generic player icons, drawn from rectangles ----

    private static void bar(GuiGraphics g, float x, float y, float w, float h, int color) { Ui.fill(g, x, y, w, h, Math.min(w, h) / 3, color); }

    private static void triangle(GuiGraphics g, float cx, float cy, float s, int dir, int color) {
        for (int i = 0; i < 8; i++) {
            float half = s * (1 - i / 8f);
            float x = dir > 0 ? cx - s / 2 + i * s / 8 : cx + s / 2 - (i + 1) * s / 8;
            Ui.fill(g, x, cy - half, s / 8 + .3f, half * 2, 0, color);
        }
    }

    private static final String[] BUTTONS = {"shuffle", "prev", "play", "next", "repeat"};
    private static float buttonX(float x, float w, int i) { return x + w * new float[] {.05f, .26f, .5f, .74f, .95f}[i]; }

    private static void controls(GuiGraphics g, Card c, ArtColor.Palette pl, float x, float y, float w, float a) {
        int white = tint(pl != null ? pl.text() : 0xF4EEFF, a), lit = tint(pl != null ? pl.secondary() : 0x9CFF6A, a), dark = tint(pl != null ? pl.background() : 0x1A1240, a);
        int sh = Media.shuffle ? lit : white, rp = Media.repeat.equals("None") ? white : lit;
        float p = buttonX(x, w, 2);
        if (pl != null) Ui.glow(g, p - 10, y - 10, 20, 20, 10, tint(pl.primary(), a * .8f));
        Ui.fill(g, p - 10, y - 10, 20, 20, 10, white);
        if (last.playing()) { bar(g, p - 4, y - 5, 3, 10, dark); bar(g, p + 1, y - 5, 3, 10, dark); }
        else triangle(g, p + 1, y, 5, 1, dark);
        float prev = buttonX(x, w, 1), next = buttonX(x, w, 3);
        bar(g, prev - 6, y - 5, 2, 10, white); triangle(g, prev + 1, y, 5, -1, white);
        triangle(g, next - 1, y, 5, 1, white); bar(g, next + 4, y - 5, 2, 10, white);
        float s = buttonX(x, w, 0);
        for (int i = 0; i < 9; i++) {
            float k = i / 8f, ease = k * k * (3 - 2 * k);
            Ui.fill(g, s - 6 + i * 1.2f, y - 3.5f + ease * 6, 1.5f, 1.5f, .7f, sh);
            Ui.fill(g, s - 6 + i * 1.2f, y + 2.5f - ease * 6, 1.5f, 1.5f, .7f, sh);
        }
        triangle(g, s + 6, y - 2.8f, 2.5f, 1, sh); triangle(g, s + 6, y + 3.2f, 2.5f, 1, sh);
        float r = buttonX(x, w, 4);
        Ui.outline(g, r - 6, y - 4, 12, 9, 4, rp);
        triangle(g, r + 1, y - 3.5f, 2.5f, 1, rp);
        if (Media.repeat.equals("Track")) Ui.fill(g, r - 1, y - 1, 2, 4, 1, rp);
    }

    /** The user's own logo file if they added one, otherwise a plain music note. */
    private static void badge(GuiGraphics g, float cx, float cy, float size, float a) {
        if (!logoChecked) {
            logoChecked = true;
            Path file = FabricLoader.getInstance().getConfigDir().resolve("mqsqnskies_spotify_logo.png");
            try {
                if (Files.exists(file)) {
                    BufferedImage src = ImageIO.read(file.toFile());
                    BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
                    var gfx = out.createGraphics();
                    gfx.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    gfx.drawImage(src, 0, 0, 128, 128, null);
                    gfx.dispose();
                    userLogo = upload(out, "logo");
                }
            } catch (Exception e) { System.err.println("[mqsqnskies] logo: " + e); }
        }
        if (userLogo != null) { image(g, userLogo, cx - size / 2, cy - size / 2, size, 128, tint(0xFFFFFF, a)); return; }
        Ui.fill(g, cx - size / 2, cy - size / 2, size, size, size / 2, tint(0xF4EEFF, a));
        Art.icon(g, "sounds", cx, cy, size * .65f, tint(0x1A1240, a));
    }

    // ---- menu preview, where the controls can be clicked ----

    /** Draws the real card inside a box; returns {x, y, scale} or null when nothing is playing. */
    static float[] preview(GuiGraphics g, float x, float y, float maxW, float menuScale) {
        follow(Media.track);
        if (Media.track == null) return null;
        Card c = Config.get.card;
        float s = Math.min(1, maxW / c.width);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        float old = Ui.pixelScale;
        Ui.pixelScale = old * s;
        float[] bob = drift(c);
        g.pose().translate(c.width / 2 + bob[0], height(c) / 2 + bob[1]);
        g.pose().rotate((float) Math.toRadians(bob[2]));
        g.pose().translate(-c.width / 2, -height(c) / 2);
        Ui.gliding = floatAmount > .001f;
        card(g, c, 1);
        Ui.gliding = false;
        Ui.pixelScale = old;
        g.pose().popMatrix();
        return new float[] {x, y, s};
    }

    /** Where the five buttons are inside the card: {name index -> x, y}. */
    static float[][] buttons() {
        Card c = Config.get.card;
        float h = height(c), art = c.art ? Math.min(c.artSize, h - 8) : 0;
        float tx = c.art ? (h - art) / 2 + art + 10 : 12, tw = c.width - tx - 10;
        float total = (c.title ? 10 * c.titleSize : 0) + (c.artist ? 10 * c.artistSize : 0) + (c.album ? 10 : 0)
            + (c.progress ? c.bar + 15 : 0) + 22;
        float y = (h - total) / 2 + 1 + total - 11;
        float[][] out = new float[5][];
        for (int i = 0; i < 5; i++) out[i] = new float[] {buttonX(tx, tw, i), y};
        return out;
    }

    static String button(int i) { return BUTTONS[i]; }
}
