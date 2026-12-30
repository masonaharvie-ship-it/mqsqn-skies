package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class SkiesScreen extends Screen {
    // Layout is the 1672x941 reference at half size, scaled to fit any window.
    private static final float VW = 836, VH = 470;
    private static final String[] TABS = {"Skies", "Particles", "Themes", "Sounds", "Payment Alerts", "Settings", "About"};
    private static final String[] DIRECTIONS = {"Natural", "Down", "Up", "Left", "Right"};
    private static final String[] SKY_TEXT = {
        "The normal Minecraft sky.", "A warm sun sinking through drifting cloud.", "A deep blue night full of twinkling stars.",
        "Soft clouds rolling over a bright day.", "Dark clouds torn by forked lightning.", "Curtains of green and violet light.",
        "A crimson moon over a dark red sky.", "Flowing neon waves dance across the sky.", "Glowing serpents winding overhead.",
        "Molten ribbons of light that fold and merge.", "Plasma filaments spiralling upward.", "Bands of shifting RGB light.",
        "Fine strands carrying pulses of light.", "Jagged currents that crackle and flicker.", "A striped retro sun over a neon ridge.",
        "Stars stretched into streaks at warp speed.", "A turning spiral galaxy overhead.", "A black hole with a burning disk.",
        "Clouds of pink and teal star gas.", "Meteors racing across the night.", "Falling green code on every side.",
        "Rippling light seen from below the sea.",
        "Sheets of neon light pouring down the sky.",
        "Scaled rainbow serpents slithering overhead.",
        "A crackling arch of seven electric bands.",
        "Stepped neon bars hanging from the heavens.",
        "Fly down a swirling tunnel of plasma.",
        "A molten mirror that ripples and folds.",
        "Straight beams sweeping in every direction.",
        "A giant infinity loop with racing light.",
        "Red, green and blue trails chasing each other.",
        "Coloured rain streaking through the night.",
        "A skyline of lit towers under a magenta haze.",
        "Bolts climbing up from the edge of the world.",
        "A churning field of every colour.",
        "Violet ripples crossing and interfering.",
        "Forked strikes in vivid neon.",
        "Two spiral galaxies tearing into each other.",
        "A huge ringed planet close by.",
        "An arc of glittering coloured stardust.",
        "Towering dark pillars of gas with burning edges.",
        "A glowing bubble blown by a dying star.",
        "Shock rings bursting from a blue star.",
        "A violet shell shattering into fragments.",
        "Layers of sharp stars slowly turning.",
        "A turning mandala of light.",
        "A blue planet rising at the horizon.",
        "Stars rushing past in an endless zoom.",
        "Bursts of starfire across the night.",
        "Golden rays above a sea of clouds.",
        "A blood dark vortex around a pale eye.",
        "A single pillar of light with floating motes.",
        "A spiral aurora turning overhead.",
        "A sky built of glinting crystal facets.",
        "A crescent moon and wandering wisps.",
        "A double rainbow on a bright day.",
        "",
        "A dragon of fire coiling through space.",
        "A vast sun behind layered evening cloud.",
        "Mist curling up toward the zenith.",
        "Castle towers and rising lanterns.",
        "Ice halos and pillars of polar light.",
        "Heavy pink cloud pouches lit by lightning.",
        "Open sea, sun glitter and gliding gulls.",
        "Soft curtains of violet light pouring down.",
        "Thick rainbow ribbons crossing overhead.",
        "Banded arches spitting sparks.",
        "Tall green spikes of polar light.",
        "Rings of plasma rushing toward you.",
        "Broad pearly waves of molten metal.",
        "A fan of red beams from a hot point.",
        "A giant double loop with racing light.",
        "Rainbow streams pouring into a swirl.",
        "Thin needles of blue and violet rain.",
        "A tight violet whirlpool of stars.",
        "A pulsing star of needle rays.",
        "A black sphere swallowing violet matter.",
        "Two great spirals joined by a bridge.",
        "A blue giant with wide shining rings.",
        "A cloudy river of pastel colour.",
        "Torn crimson clouds with bright embers.",
        "Wispy emerald filaments of gas.",
        "A white star throwing blue shock waves.",
        "A bright dawn line with rising light.",
        "Fine strands carrying fast pulses.",
        "Teal and magenta curtains melting together.",
        "A storm swell with glowing crests.",
        "Nested rings turning without end.",
        "Shards of every colour flying apart.",
        "Colour bands twisting down a funnel.",
        "A violet downpour over glowing mist.",
        "Magenta lightning beating like a heart.",
        "A tilted galaxy inside electric cloud.",
        "Layered violet storm and lightning.",
        "Pink and blue clouds arcing everywhere.",
        "An erupting sun with curling tongues.",
        "A broken sky with light in the cracks.",
        "Soft folded sheets of pink and blue.",
        "Interlocking hoops slowly rotating."};

    private record Hit(float x, float y, float w, float h, Runnable run) {}
    private record Slider(String key, float x, float y, float w, float min, float max, Consumer<Float> set) {}
    private final List<Hit> hits = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private final Config.SkyOpts thumb = new Config.SkyOpts();
    private Slider dragging;
    private static int tab = 0;
    private int scroll, maxScroll, lastScroll, category, selectedSky, selectedParticle, selectedTheme, page;
    private String query = "", typed = "", hovered = "", hoverNow = "";
    private boolean editing;
    private float scale = 1, ox, oy, mx, my, step, slide = 1, open;
    private float clickX, clickY;
    private long lastFrame = System.nanoTime(), clickedAt, picked, closingAt;
    private Themes.Theme previous;
    private float fade = 1;

    public SkiesScreen() {
        super(Component.literal("MQSQN'S SKIES"));
        selectedSky = Math.floorMod(Config.get.sky, Catalog.SKIES.length);
        selectedTheme = current();
        thumb.thickness = .8f;
        Sounds.ui(Sounds.OPEN);
    }

    private static int current() {
        Config c = Config.get;
        if (c.seasonal) {
            var date = java.time.LocalDate.now();
            int m = date.getMonthValue(), d = date.getDayOfMonth();
            String n = m == 12 && d >= 27 || m == 1 && d <= 5 ? "New Year's" : m == 12 ? "Christmas Wonderland" : m <= 2 && !(m == 2 && d <= 14) ? "Winter Frost"
                : m == 2 ? "Valentine's" : m <= 5 ? "Spring Bloom" : m <= 8 ? "Summer Sunset" : m == 10 ? "Halloween" : "Autumn Leaves";
            for (int i = 0; i < Themes.ALL.length; i++) if (Themes.ALL[i].name().equals(n)) return i;
        }
        return Math.floorMod(c.menuTheme, Themes.ALL.length);
    }
    private Themes.Theme theme() { return Themes.ALL[current()]; }

    @Override
    public void renderBackground(GuiGraphics g, int x, int y, float delta) {}

    private int accent() {
        int now = theme().accent();
        return 0xFF000000 | (previous == null ? now : Themes.mix(previous.accent(), now, fade));
    }
    private static int alpha(int color, float a) { return Themes.rgb(color, a); }

    private void panel(GuiGraphics g, float x, float y, float w, float h) {
        float pulse = .55f + .25f * (float) Math.sin(System.nanoTime() / 6.0e8 + x * .01);
        Ui.glow(g, x, y, w, h, 12, alpha(accent(), pulse));
        Ui.fill(g, x, y, w, h, 12, alpha(Themes.mix(0x0D0518, theme().top(), .3f), Math.max(0, Math.min(1, Config.get.menuOpacity))));
        Ui.outline(g, x, y, w, h, 12, alpha(accent(), .6f + pulse * .4f));
    }

    /** Eases a named value towards its target, independent of frame rate. */
    private float ease(String key, float target) {
        float v = anim.getOrDefault(key, target);
        v += (target - v) * step;
        anim.put(key, v);
        return v;
    }

    private void frame(GuiGraphics g, String key, float x, float y, float w, float h, boolean on) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        if (over) hoverNow = key;
        float t = anim.getOrDefault("h" + key, 0f);
        t += ((over ? 1 : 0) - t) * step;
        anim.put("h" + key, t);
        float grow = t * 1.2f;
        x -= grow; y -= grow; w += grow * 2; h += grow * 2;
        if (on || t > .02f) Ui.glow(g, x, y, w, h, 7, alpha(accent(), on ? 1 : t));
        Ui.fill(g, x, y, w, h, 7, on ? alpha(accent(), .7f) : alpha(accent(), .1f + .25f * t));
        Ui.outline(g, x, y, w, h, 7, alpha(accent(), on ? 1 : .4f + .6f * t));
    }

    private void button(GuiGraphics g, float x, float y, float w, float h, String label, boolean on, Runnable run) {
        frame(g, tab + ":" + label + x + "," + y, x, y, w, h, on);
        Ui.centered(g, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, run));
    }

    private float slider(GuiGraphics g, float x, float y, float w, String label, float value, float min, float max, Consumer<Float> set) {
        String shown = max <= 1.6f ? Math.round(value * 100) + "%" : String.format("%.1fx", value);
        Ui.text(g, label, x, y, 0xFFE8E0F8);
        Ui.text(g, shown, x + w - Ui.width(shown), y, 0xFFFFFFFF);
        String key = tab + label + x + y;
        float fill = (ease("s" + key, value) - min) / (max - min) * w, ty = y + 13;
        fill = Math.max(0, Math.min(w, fill));
        Ui.fill(g, x, ty, w, 3, 2, 0xFF2C1C46);
        if (fill > 1) Ui.fill(g, x, ty, fill, 3, 2, accent());
        Ui.glow(g, x + fill - 4, ty - 2.5f, 8, 8, 4, accent());
        Ui.fill(g, x + fill - 4, ty - 2.5f, 8, 8, 4, 0xFFFFFFFF);
        sliders.add(new Slider(key, x, ty - 5, w, min, max, set));
        return y + 24;
    }

    private void icon(GuiGraphics g, int which, float x, float y) {
        int w = 0xFFFFFFFF, hole = 0xFF2A1048;
        switch (which) {
            case 0 -> { Ui.fill(g, x, y + 6, 16, 8, 4, w); Ui.fill(g, x + 3, y + 2, 8, 8, 4, w); }
            case 1 -> { Ui.particle(g, x + 6, y + 8, 8, 1, w); Ui.particle(g, x + 13, y + 3, 5, 1, w); Ui.particle(g, x + 13, y + 13, 4, 1, w); }
            case 2 -> { Ui.fill(g, x + 1, y, 15, 15, 8, w); for (float[] d : new float[][] {{4,4},{9,3},{11,8},{4,9}}) Ui.fill(g, x + d[0], y + d[1], 3, 3, 2, hole); }
            case 3 -> { Ui.fill(g, x, y + 5, 5, 6, 1, w); Ui.fill(g, x + 4, y + 2, 4, 12, 2, w); Ui.fill(g, x + 10, y + 5, 2, 6, 1, w); Ui.fill(g, x + 13, y + 2, 2, 12, 1, w); }
            case 4 -> { Ui.fill(g, x, y + 2, 16, 12, 3, w); Ui.fill(g, x, y + 5, 16, 2.5f, 0, hole); }
            case 5 -> { for (int i = 0; i < 8; i++) Ui.fill(g, x + 6 + (float) Math.cos(i * .785) * 6, y + 6 + (float) Math.sin(i * .785) * 6, 4, 4, 1, w);
                        Ui.fill(g, x + 3, y + 3, 10, 10, 5, w); Ui.fill(g, x + 6, y + 6, 4, 4, 2, hole); }
            default -> { Ui.fill(g, x + 1, y, 15, 15, 8, w); Ui.fill(g, x + 7.5f, y + 3, 2.5f, 2.5f, 1, hole); Ui.fill(g, x + 7.5f, y + 7, 2.5f, 5, 1, hole); }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long nanos = System.nanoTime();
        float dt = Math.min(.1f, (nanos - lastFrame) / 1.0e9f);
        lastFrame = nanos;
        step = 1 - (float) Math.exp(-dt * 16);
        float closing = closingAt == 0 ? 0 : (System.currentTimeMillis() - closingAt) / 180f;
        if (closing >= 1) { minecraft.setScreen(null); return; }
        open = Math.min(1, open + dt * 4.5f);
        float shown = (1 - (float) Math.pow(1 - open, 3)) * (1 - closing);
        slide = Math.min(1, slide + dt * 4.5f);
        fade = Math.min(1, fade + dt * 2.5f);
        hits.clear(); sliders.clear(); hoverNow = "";

        if (dragging == null) scale = Math.min(width / VW, height / VH) * Math.max(.5f, Math.min(1.3f, Config.get.menuScale)) / 1.3f;
        float zoom = scale * (.88f + .12f * shown);
        ox = (width - VW * zoom) / 2; oy = (height - VH * zoom) / 2 + (1 - shown) * 30;
        mx = (mouseX - ox) / zoom; my = (mouseY - oy) / zoom;
        Ui.pixelScale = zoom * (float) minecraft.getWindow().getGuiScale();
        Config c = Config.get;
        Themes.Theme th = theme();
        g.fill(0, 0, width, height, alpha(th.top(), .35f * shown));
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(zoom, zoom);

        if (c.backdrop) {
            if (previous != null && fade < 1) Themes.scene(g, previous, 6, 6, VW - 12, VH - 12, c.menuOpacity * shown);
            Themes.scene(g, th, 6, 6, VW - 12, VH - 12, c.menuOpacity * shown * (previous == null ? 1 : fade));
        }
        panel(g, 18, 34, 129, 418);
        Ui.logo(g, "MQSQN'S", 82, 52, 0xFFEFE4FF, accent());
        Ui.logo(g, "SKIES", 82, 75, accent(), accent());
        float marker = ease("marker", 110 + tab * 40);
        frame(g, "marker", 25, marker, 116, 30, true);
        for (int i = 0; i < TABS.length; i++) {
            final int t = i;
            float y = 110 + i * 40;
            if (tab != i && mx >= 25 && mx < 141 && my >= y && my < y + 30) { frame(g, "tab" + i, 25, y, 116, 30, false); }
            icon(g, i, 32, y + 7);
            Ui.text(g, TABS[i], 55, y + 11, 0xFFFFFFFF);
            hits.add(new Hit(25, y, 116, 30, () -> {
                if (tab != t) { tab = t; scroll = 0; category = 0; page = 0; query = ""; editing = false; slide = 0; Sounds.ui(Sounds.TAB); }
            }));
        }

        g.pose().pushMatrix();
        g.pose().translate((float) Math.pow(1 - slide, 3) * 46, 0);
        if (scroll != lastScroll) { anim.put("scroll", (float) Math.signum(scroll - lastScroll) * 24); lastScroll = scroll; }
        float bump = ease("scroll", 0);
        if (tab < 2) {
            panel(g, 153, 15, 470, 442);
            g.pose().pushMatrix();
            g.pose().translate(0, bump * .4f);
            if (tab == 0) skyList(g); else particleList(g);
            g.pose().popMatrix();
            if (tab == 0) skyPreview(g); else particlePreview(g);
            float since = (System.currentTimeMillis() - picked) / 300f;
            if (since < 1) Ui.fill(g, 631, 21, 182, 137, 10, alpha(accent(), .5f * (1 - since)));
        } else if (tab == 2) themes(g);
        else {
            panel(g, 153, 15, 666, 442);
            if (tab == 3) sounds(g);
            else if (tab == 4) payments(g);
            else if (tab == 5) settings(g);
            else about(g);
        }
        // fades new sections in
        if (slide < 1) Ui.fill(g, 153, 15, 666, 442, 12, alpha(th.top(), (1 - slide) * .6f));
        g.pose().popMatrix();

        button(g, 794, 2, 26, 22, "X", false, this::onClose);
        float since = (System.currentTimeMillis() - clickedAt) / 280f;
        if (since < 1) {
            float r = 4 + since * 22;
            Ui.outline(g, clickX - r, clickY - r, r * 2, r * 2, r, alpha(0xFFFFFF, .8f * (1 - since)));
        }
        Themes.particles(g, th, VW, VH);
        g.pose().popMatrix();

        if (!hoverNow.equals(hovered)) {
            if (!hoverNow.isEmpty() && closingAt == 0) Sounds.ui(Sounds.HOVER);
            hovered = hoverNow;
        }
    }

    private void settings(GuiGraphics g) {
        Config c = Config.get;
        Ui.text(g, "Settings", 172, 30, 0xFFFFFFFF);
        button(g, 172, 52, 220, 28, "Sky effects: " + (c.skies ? "ON" : "OFF"), c.skies, () -> c.skies = !c.skies);
        button(g, 172, 88, 220, 28, "World particles: " + (c.particles ? "ON" : "OFF"), c.particles, () -> c.particles = !c.particles);
        button(g, 172, 124, 220, 28, "Theme background: " + (c.backdrop ? "ON" : "OFF"), c.backdrop, () -> c.backdrop = !c.backdrop);
        float y = slider(g, 172, 172, 300, "Menu Scale", c.menuScale, .5f, 1.3f, v -> c.menuScale = Math.round(v * 10) / 10f);
        slider(g, 172, y + 4, 300, "Menu Background Opacity", c.menuOpacity, 0, 1, v -> c.menuOpacity = v);
        button(g, 172, 240, 220, 28, "Reset all settings", false, () -> { Config.get = new Config(); selectedSky = Config.get.sky; selectedTheme = current(); anim.clear(); });
    }

    private void about(GuiGraphics g) {
        Ui.logo(g, "MQSQN'S SKIES", 486, 90, 0xFFFFFFFF, accent());
        String[] about = {"Procedural skies and particles for Minecraft.", "Version 0.6.0", "Minecraft 1.21.11, Fabric", "Made by MQSQN", "Font: Poppins (SIL Open Font License)"};
        for (int i = 0; i < about.length; i++) Ui.centered(g, about[i], 486, 140 + i * 18, 0xFFE8E0F8);
    }

    private void sounds(GuiGraphics g) {
        Config c = Config.get;
        Ui.text(g, "Menu sounds", 172, 30, 0xFFFFFFFF);
        for (int i = 0; i < Sounds.UI.length; i++) {
            final int k = i;
            float y = 56 + i * 58;
            button(g, 172, y, 220, 30, Sounds.UI_NAMES[i] + ": " + (c.uiOn[i] ? "ON" : "OFF"), c.uiOn[i], () -> c.uiOn[k] = !c.uiOn[k]);
            slider(g, 414, y + 4, 280, "Volume", c.uiVolume[i], 0, 1, v -> c.uiVolume[k] = v);
            button(g, 718, y, 80, 30, "Preview", false, () -> Sounds.play(Sounds.UI[k], c.uiVolume[k], 1));
        }
    }

    private void payments(GuiGraphics g) {
        Config c = Config.get;
        Ui.text(g, "Payment Alerts", 172, 30, 0xFFFFFFFF);
        Ui.text(g, "Plays a sound when a player pays you on DonutSMP.", 172, 46, 0xFFC0B0E0);
        button(g, 172, 70, 300, 30, "Payment sounds: " + (c.payments ? "ON" : "OFF"), c.payments, () -> c.payments = !c.payments);
        Ui.text(g, "Sound", 172, 120, 0xFFE8E0F8);
        button(g, 172, 134, 34, 28, "<", false, () -> c.sound = Sounds.next(c.sound, -1));
        button(g, 210, 134, 224, 28, c.sound.replace('_', ' '), false, () -> Sounds.play(c.sound, c.volume, 1));
        button(g, 438, 134, 34, 28, ">", false, () -> c.sound = Sounds.next(c.sound, 1));
        Ui.text(g, "Minimum amount (click, type like 500K or 1M, press Enter)", 172, 182, 0xFFE8E0F8);
        button(g, 172, 196, 300, 28, editing ? typed + "|" : Payment.format(c.soundMin), editing, () -> { editing = true; typed = ""; });
        slider(g, 172, 246, 300, "Volume", c.volume, 0, 1, v -> c.volume = v);
        button(g, 172, 290, 300, 32, "Test sound", true, () -> Sounds.play(c.sound, c.volume, 1));
    }

    private void themes(GuiGraphics g) {
        Config c = Config.get;
        panel(g, 153, 15, 666, 62);
        Ui.text(g, "Menu Themes", 168, 29, 0xFFFFFFFF);
        Ui.text(g, "Changes the menu only", 168, 49, 0xFFC0B0E0);
        button(g, 330, 33, 150, 26, "Theme particles: " + (c.themeParticles ? "ON" : "OFF"), c.themeParticles, () -> c.themeParticles = !c.themeParticles);
        slider(g, 500, 35, 140, "Density", c.pDensity, 0, 1.5f, v -> c.pDensity = v);
        slider(g, 660, 35, 140, "Speed", c.pSpeed, 0, 3, v -> c.pSpeed = v);

        panel(g, 153, 80, 470, 377);
        Ui.fill(g, 159, 85, 172, 26, 8, alpha(accent(), .12f));
        Ui.outline(g, 159, 85, 172, 26, 8, alpha(accent(), .6f));
        Ui.text(g, query.isEmpty() ? "Search themes..." : query + "|", 167, 94, query.isEmpty() ? 0xFFA08CC0 : 0xFFFFFFFF);
        String[] cats = {"All", "Seasonal", "Nature", "Fantasy", "Space", "Favs"};
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            button(g, 336 + i * 47, 86, 44, 24, cats[i], category == i, () -> { if (category != k) { category = k; page = 0; slide = 0; Sounds.ui(Sounds.TAB); } });
        }
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < Themes.ALL.length; i++)
            if (matches(Themes.ALL[i].name()) && (category == 0 || category == 5 && c.themeFavorites.contains(i) || Themes.ALL[i].cat() == category)) list.add(i);
        int pages = Math.max(1, (list.size() + 19) / 20);
        page = Math.min(page, pages - 1);
        for (int n = page * 20; n < Math.min(list.size(), page * 20 + 20); n++) {
            final int id = list.get(n);
            Themes.Theme th = Themes.ALL[id];
            float x = 159 + (n % 5) * 92, y = 117 + ((n % 20) / 5) * 73;
            frame(g, "theme" + id, x, y, 88, 69, selectedTheme == id);
            Themes.scene(g, th, x + 2, y + 2, 84, 65, 1);
            Ui.fill(g, x + 2, y + 52, 84, 15, 0, 0xB0100420);
            Ui.centered(g, Ui.width(th.name()) > 84 ? th.name().split(" ")[0] : th.name(), x + 44, y + 55, 0xFFFFFFFF);
            if (current() == id) Ui.fill(g, x + 6, y + 6, 8, 8, 4, 0xFFFFFFFF);
            Ui.particle(g, x + 78, y + 10, 8, 1, c.themeFavorites.contains(id) ? 0xFFFFD040 : 0x50FFFFFF);
            // star first, so it wins over the card underneath
            hits.add(new Hit(x + 68, y, 20, 20, () -> { if (!c.themeFavorites.remove(id)) c.themeFavorites.add(id); }));
            hits.add(new Hit(x, y, 88, 69, () -> { selectedTheme = id; picked = System.currentTimeMillis(); Sounds.ui(Sounds.SELECT); }));
        }
        button(g, 328, 411, 24, 18, "<", false, () -> { page = Math.floorMod(page - 1, pages); slide = .4f; });
        Ui.centered(g, (page + 1) + " / " + pages, 388, 416, 0xFFFFFFFF);
        button(g, 424, 411, 24, 18, ">", false, () -> { page = Math.floorMod(page + 1, pages); slide = .4f; });
        button(g, 159, 431, 120, 22, "Random Theme", false, () -> { selectedTheme = new Random().nextInt(Themes.ALL.length); apply(selectedTheme); });
        button(g, 285, 431, 120, 22, "Reset Theme", false, () -> {
            selectedTheme = 0; apply(0);
            c.pDensity = .7f; c.pSpeed = 1; c.pSize = 1; c.pOpacity = .85f; c.pIntensity = 1; c.pDirection = 0;
        });

        panel(g, 627, 80, 192, 377);
        Themes.Theme th = Themes.ALL[selectedTheme];
        Themes.scene(g, th, 631, 85, 184, 98, 1);
        float since = (System.currentTimeMillis() - picked) / 350f;
        if (since < 1) Ui.fill(g, 631, 85, 184, 98, 0, alpha(0x14062A, 1 - since));
        Ui.outline(g, 631, 85, 184, 98, 4, accent());
        Ui.text(g, th.name(), 635, 188, 0xFFFFFFFF);
        wrap(g, th.about(), 635, 201, 176);
        float y = slider(g, 635, 226, 174, "Background Opacity", c.menuOpacity, 0, 1, v -> c.menuOpacity = v);
        y = slider(g, 635, y, 174, "Particle Intensity", c.pIntensity, 0, 1.5f, v -> c.pIntensity = v);
        y = slider(g, 635, y, 174, "Particle Size", c.pSize, .5f, 2, v -> c.pSize = v);
        y = slider(g, 635, y, 174, "Particle Opacity", c.pOpacity, 0, 1, v -> c.pOpacity = v);
        button(g, 635, y + 1, 174, 18, "Direction: " + DIRECTIONS[c.pDirection], false, () -> c.pDirection = (c.pDirection + 1) % DIRECTIONS.length);
        button(g, 635, y + 23, 174, 18, "Seasonal auto: " + (c.seasonal ? "ON" : "OFF"), c.seasonal, () -> {
            previous = theme(); fade = 0; c.seasonal = !c.seasonal;
        });
        button(g, 634, 425, 176, 28, current() == selectedTheme ? "Applied" : "Apply Theme", true, () -> apply(selectedTheme));
    }

    private void apply(int id) {
        previous = theme();
        fade = 0;
        Config.get.menuTheme = id;
        Config.get.seasonal = false;
    }

    private void header(GuiGraphics g, String hint, String[] cats) {
        Ui.fill(g, 159, 21, 388, 26, 8, alpha(accent(), .08f));
        Ui.outline(g, 159, 21, 388, 26, 8, alpha(accent(), .6f));
        Ui.outline(g, 168, 28, 9, 9, 5, 0xFFFFFFFF);
        Ui.fill(g, 175.5f, 35.5f, 3.5f, 3.5f, 1, 0xFFFFFFFF);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Ui.text(g, query.isEmpty() ? hint : query + (caret ? "|" : ""), 189, 30, query.isEmpty() ? 0xFFA08CC0 : 0xFFFFFFFF);
        button(g, 552, 21, 30, 26, "", category == cats.length, () -> { category = category == cats.length ? 0 : cats.length; scroll = 0; Sounds.ui(Sounds.TAB); });
        Ui.particle(g, 567, 34, 10, 4, 0xFFFFFFFF);
        float w = 458f / cats.length;
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            button(g, 159 + i * w, 55, w - 5, 24, cats[i], category == i, () -> { if (category != k) { category = k; scroll = 0; slide = 0; Sounds.ui(Sounds.TAB); } });
        }
    }
    private boolean matches(String name) { return name.toLowerCase().contains(query.toLowerCase()); }

    private void scrollbar(GuiGraphics g, int rows, int total) {
        maxScroll = Math.max(0, total - rows);
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            float h = 330f * rows / total;
            Ui.fill(g, 614, 90 + (330 - h) * scroll / maxScroll, 4, h, 2, accent());
        }
    }

    private void skyList(GuiGraphics g) {
        Config c = Config.get;
        String[] cats = {"All", "Normal", "Neon", "Galaxy", "Special", "Abstract"};
        header(g, "Search " + (Catalog.SKIES.length - 1) + " skies...", cats);
        List<Catalog.Sky> list = new ArrayList<>();
        for (Catalog.Sky s : Catalog.SKIES)
            if (s != null && matches(s.name()) && (category == 0 || category == cats.length && c.favorites.contains(s.id())
                    || category < cats.length && s.category().equals(cats[category]))) list.add(s);
        int cols = 5, rows = 5;
        scrollbar(g, rows, (list.size() + cols - 1) / cols);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            Catalog.Sky s = list.get(i);
            float x = 159 + (i % cols) * 90, y = 89 + (i / cols - scroll) * 67;
            boolean on = selectedSky == s.id();
            frame(g, "sky" + s.id(), x, y, 86, 63, on);
            Ui.sky(g, x + 2, y + 2, 82, 46, s.id(), thumb, 1);
            Ui.centered(g, Ui.width(s.name()) > 84 ? s.name().split(" ")[0] : s.name(), x + 43, y + 51, 0xFFFFFFFF);
            if (c.sky == s.id()) { Ui.fill(g, x + 71, y + 4, 11, 11, 6, 0xFFFFFFFF); Ui.fill(g, x + 74, y + 7, 5, 5, 3, accent()); }
            hits.add(new Hit(x, y, 86, 63, () -> { selectedSky = s.id(); picked = System.currentTimeMillis(); Sounds.ui(Sounds.SELECT); }));
        }
        button(g, 159, 427, 150, 24, c.favorites.contains(selectedSky) ? "Remove Favorite" : "Add to Favorites", false,
            () -> { if (!c.favorites.remove(selectedSky)) c.favorites.add(selectedSky); });
        button(g, 316, 427, 140, 24, "Random Sky", false, () -> {
                do selectedSky = 1 + new Random().nextInt(Catalog.SKIES.length - 1); while (Catalog.SKIES[selectedSky] == null);
            });
        button(g, 463, 427, 140, 24, "Reset Settings", false, () -> c.skyOpts.remove(selectedSky));
    }

    private void skyPreview(GuiGraphics g) {
        Config c = Config.get;
        Catalog.Sky s = Catalog.SKIES[selectedSky];
        Config.SkyOpts o = c.skyOpts.computeIfAbsent(s.id(), k -> new Config.SkyOpts());
        panel(g, 625, 15, 194, 442);
        Ui.glow(g, 631, 21, 182, 137, 10, accent());
        Ui.sky(g, 631, 21, 182, 137, s.id(), o, 1);
        Ui.outline(g, 631, 21, 182, 137, 11, accent());
        Ui.text(g, s.name(), 635, 166, 0xFFFFFFFF);
        wrap(g, SKY_TEXT[s.id()], 635, 180, 176);
        if (s.id() != 0) {
            float y = slider(g, 635, 206, 174, "Animation Speed", o.speed, 0, 3, v -> o.speed = v);
            y = slider(g, 635, y, 174, "Brightness", o.brightness, .2f, 2, v -> o.brightness = v);
            y = slider(g, 635, y, 174, "Opacity", o.opacity, 0, 1, v -> o.opacity = v);
            y = slider(g, 635, y, 174, "Glow Intensity", o.glow, 0, 1, v -> o.glow = v);
            if (s.waves()) {
                y = slider(g, 635, y, 174, "Wave Count", o.count, 0, 1, v -> o.count = v);
                y = slider(g, 635, y, 174, "Wave Thickness", o.thickness, 0, 1, v -> o.thickness = v);
            }
            button(g, 635, y + 2, 174, 20, "Direction: " + (o.reverse ? "Reverse" : "Forward"), false, () -> o.reverse = !o.reverse);
        }
        button(g, 634, 422, 176, 28, c.sky == s.id() ? "Applied" : "Apply Sky", true, () -> c.sky = s.id());
    }

    private void wrap(GuiGraphics g, String text, float x, float y, int max) {
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (Ui.width(next) > max && !line.isEmpty()) { Ui.text(g, line, x, y, 0xFFC0B0E0); y += 10; line = word; }
            else line = next;
        }
        Ui.text(g, line, x, y, 0xFFC0B0E0);
    }

    private void particleList(GuiGraphics g) {
        Config c = Config.get;
        String[] cats = {"All", "Cosmic", "Magical", "Nature", "Neon", "Active"};
        header(g, "Search " + Catalog.PARTICLES.length + " particles...", cats);
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < Catalog.PARTICLES.length; i++) {
            Catalog.Particle p = Catalog.PARTICLES[i];
            boolean active = c.active.containsKey(p.name());
            if (matches(p.name()) && (category == 0 || category >= 5 && active || p.category().equals(cats[Math.min(category, 5)]))) list.add(i);
        }
        int cols = 4, rows = 5;
        scrollbar(g, rows, (list.size() + cols - 1) / cols);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            int id = list.get(i);
            Catalog.Particle p = Catalog.PARTICLES[id];
            float x = 159 + (i % cols) * 113, y = 89 + (i / cols - scroll) * 67;
            frame(g, "part" + id, x, y, 108, 63, selectedParticle == id);
            Ui.fill(g, x + 2, y + 2, 104, 46, 6, alpha(0x090314, c.menuOpacity));
            swarm(g, id, x + 2, y + 2, 104, 46, 9, 1, 1, 1, c.active.containsKey(p.name()) && c.active.get(p.name()).rainbow);
            Ui.centered(g, p.name(), x + 54, y + 51, 0xFFFFFFFF);
            if (c.active.containsKey(p.name())) { Ui.fill(g, x + 93, y + 4, 11, 11, 6, 0xFFFFFFFF); Ui.fill(g, x + 96, y + 7, 5, 5, 3, accent()); }
            hits.add(new Hit(x, y, 108, 63, () -> { selectedParticle = id; picked = System.currentTimeMillis(); Sounds.ui(Sounds.SELECT); }));
        }
        float y = slider(g, 163, 428, 300, "Master amount", c.master, 0, 1, v -> c.master = v);
        button(g, 480, 427, 123, 24, "Clear all (" + c.active.size() + ")", false, () -> c.active.clear());
    }

    /** 2D version of the in-world motion, used by thumbnails and the preview. */
    private void swarm(GuiGraphics g, int id, float x, float y, float w, float h, int count, float size, float speed, float opacity, boolean rainbow) {
        Catalog.Particle p = Catalog.PARTICLES[id];
        double time = (System.nanoTime() / 1.0e9) % 3600.0;
        Random rnd = new Random(id * 991L + 7);
        for (int i = 0; i < count; i++) {
            float a = rnd.nextFloat(), b = rnd.nextFloat(), k = rnd.nextFloat();
            double t = time * speed * (.6 + k * .8), ph = k * 6.283;
            double px = a, py = b; // screen space, y down
            switch (p.motion()) {
                case 0 -> { px += t * .03; py += Math.sin(t * .5 + ph) * .05; }
                case 1 -> { py += t * .16; px += Math.sin(t + ph) * .05; }
                case 2 -> { py -= t * .1; px += Math.sin(t * 1.3 + ph) * .03; }
                case 3 -> { px += t * .5; py += t * .22; }
                case 4 -> { px += Math.cos(t * .7 + ph) * .12; py += Math.sin(t * .7 + ph) * .12; }
                default -> { px += Math.sin(t * 1.7 + ph) * .1; py += Math.cos(t * 1.3 + ph) * .1; }
            }
            float r = Math.min(Math.min(w, h) * .25f, (2 + p.size() * 18) * size * (.7f + k * .6f) * (h / 80f + .4f));
            float sx = x + r + (float) (px - Math.floor(px)) * (w - 2 * r), sy = y + r + (float) (py - Math.floor(py)) * (h - 2 * r);
            int rgb = p.rainbow() || rainbow ? java.awt.Color.HSBtoRGB((float) (k + time * .1), .7f, 1f) : p.color();
            float a2 = opacity * (.75f + .25f * (float) Math.sin(t * 3 + ph * 3));
            Ui.particle(g, sx, sy, r, p.shape(), alpha(rgb, Math.max(0, Math.min(1, a2))));
        }
    }

    private void particlePreview(GuiGraphics g) {
        Config c = Config.get;
        Catalog.Particle p = Catalog.PARTICLES[selectedParticle];
        Config.PartOpts set = c.active.get(p.name());
        panel(g, 625, 15, 194, 442);
        Ui.glow(g, 631, 21, 182, 137, 10, accent());
        Ui.fill(g, 631, 21, 182, 137, 10, alpha(0x090314, c.menuOpacity));
        Ui.outline(g, 631, 21, 182, 137, 10, accent());
        int count = set == null ? 24 : Math.round(48 * c.master * set.intensity);
        swarm(g, selectedParticle, 633, 23, 178, 133, count, set == null ? 1 : set.size, set == null ? 1 : set.speed,
            set == null ? 1 : set.opacity, set != null && set.rainbow);
        Ui.text(g, p.name(), 635, 166, 0xFFFFFFFF);
        String[] moves = {"drifting", "falling", "rising", "streaking", "orbiting", "darting"};
        wrap(g, p.category() + " particles, " + moves[p.motion()] + " around you.", 635, 180, 176);
        if (set != null) {
            float y = slider(g, 635, 206, 174, "Amount", set.intensity, 0, 1, v -> set.intensity = v);
            y = slider(g, 635, y, 174, "Size", set.size, .25f, 3, v -> set.size = v);
            y = slider(g, 635, y, 174, "Speed", set.speed, 0, 3, v -> set.speed = v);
            y = slider(g, 635, y, 174, "Opacity", set.opacity, 0, 1, v -> set.opacity = v);
            button(g, 635, y + 2, 174, 20, "Rainbow: " + (set.rainbow ? "ON" : "OFF"), set.rainbow, () -> set.rainbow = !set.rainbow);
        } else wrap(g, "Apply this effect to unlock its settings.", 635, 214, 176);
        button(g, 634, 422, 176, 28, set == null ? "Apply Particles" : "Remove", true, () -> {
            if (c.active.remove(p.name()) == null) c.active.put(p.name(), new Config.PartOpts());
        });
    }

    private void drag(Slider s, double x) {
        float f = (float) Math.max(0, Math.min(1, (x - s.x()) / s.w()));
        s.set().accept(s.min() + f * (s.max() - s.min()));
    }
    private void commit() {
        double v = Payment.amount(typed);
        if (v >= 0) Config.get.soundMin = v;
        editing = false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (closingAt != 0) return true;
        double x = mouseLocalX(e.x()), y = mouseLocalY(e.y());
        if (editing) commit();
        for (Slider s : sliders)
            if (x >= s.x() - 5 && x <= s.x() + s.w() + 5 && y >= s.y() - 2 && y <= s.y() + 13) { dragging = s; drag(s, x); Sounds.ui(Sounds.CLICK); return true; }
        for (Hit h : hits)
            if (x >= h.x() && x < h.x() + h.w() && y >= h.y() && y < h.y() + h.h()) {
                clickX = (float) x; clickY = (float) y; clickedAt = System.currentTimeMillis();
                Sounds.ui(Sounds.CLICK);
                h.run().run();
                return true;
            }
        return super.mouseClicked(e, doubled);
    }
    private double mouseLocalX(double x) { return (x - ox) / scale; }
    private double mouseLocalY(double y) { return (y - oy) / scale; }
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging != null) { drag(dragging, mouseLocalX(e.x())); return true; }
        return super.mouseDragged(e, dx, dy);
    }
    @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragging = null; return super.mouseReleased(e); }
    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(sy)));
        return true;
    }
    @Override
    public boolean charTyped(CharacterEvent e) {
        String ch = Character.toString(e.codepoint());
        if (editing) {
            if (ch.matches("[0-9.,kKmMbB]") && typed.length() < 14) typed += ch;
            return true;
        }
        if (tab < 3 && query.length() < 30) { query += ch; scroll = 0; page = 0; return true; }
        return false;
    }
    @Override
    public boolean keyPressed(KeyEvent e) {
        if (editing) {
            if (e.key() == 257 || e.key() == 335) commit();
            else if (e.key() == 256) editing = false;
            else if (e.key() == 259 && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
            return true;
        }
        if (e.key() == 259 && !query.isEmpty()) { query = query.substring(0, query.length() - 1); return true; }
        return super.keyPressed(e);
    }
    @Override
    public void onClose() {
        if (closingAt != 0) return;
        closingAt = System.currentTimeMillis();
        Sounds.ui(Sounds.CLOSE);
    }
    @Override
    public void removed() { Config.save(); }
    @Override
    public boolean isPauseScreen() { return false; }
}
