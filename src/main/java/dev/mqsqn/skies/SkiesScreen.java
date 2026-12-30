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
    private static final String[] TABS = {"Skies", "Particles", "Themes", "Settings", "About", "Payments"};
    private static final String[] THEMES = {"Purple","Blue","Cyan","Pink","Red","Green","Emerald","Gold","Orange","White","Dark Grey","Midnight","Rainbow","Cyberpunk","AMOLED Black"};
    private static final int[] ACCENTS = {0x9B30FF,0x2F6BFF,0x20C8E8,0xFF3FA4,0xE83344,0x44C83C,0x12A877,0xE8B72A,0xFF7A1F,0xB8B8CC,0x7A7A86,0x4A52B8,0,0xD8C41E,0x8A2BE2};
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
    private record Slider(float x, float y, float w, float min, float max, Consumer<Float> set) {}
    private final List<Hit> hits = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private final Config.SkyOpts thumb = new Config.SkyOpts();
    private Slider dragging;
    private static int tab = 0;
    private int scroll, maxScroll, category, selectedSky, selectedParticle;
    private String query = "";
    private float scale = 1, ox, oy, mx, my;

    public SkiesScreen() {
        super(Component.literal("MQSQN'S SKIES"));
        selectedSky = Math.floorMod(Config.get.sky, Catalog.SKIES.length);
        thumb.thickness = .8f;
    }

    @Override
    public void renderBackground(GuiGraphics g, int x, int y, float delta) {}

    private int accent() {
        if (Config.get.theme == 12) return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 6000) / 6000f, .7f, 1f);
        return 0xFF000000 | ACCENTS[Math.floorMod(Config.get.theme, ACCENTS.length)];
    }
    private static int alpha(int color, float a) { return (color & 0xFFFFFF) | Math.round(a * 255) << 24; }
    private int panelColor() { return alpha(Config.get.theme == 14 ? 0 : 0x0D0518, Math.max(0, Math.min(1, Config.get.menuOpacity))); }

    private void panel(GuiGraphics g, float x, float y, float w, float h) {
        Ui.glow(g, x, y, w, h, 10, alpha(accent(), .7f));
        Ui.fill(g, x, y, w, h, 10, panelColor());
        Ui.outline(g, x, y, w, h, 10, alpha(accent(), .85f));
    }

    private void frame(GuiGraphics g, String key, float x, float y, float w, float h, boolean on) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        float t = hover.getOrDefault(key, 0f);
        t += ((over ? 1 : 0) - t) * .25f;
        hover.put(key, t);
        if (on || t > .02f) Ui.glow(g, x, y, w, h, 7, alpha(accent(), on ? 1 : t));
        Ui.fill(g, x, y, w, h, 7, on ? alpha(accent(), .75f) : alpha(accent(), .08f + .25f * t));
        Ui.outline(g, x, y, w, h, 7, alpha(accent(), on ? 1 : .45f + .5f * t));
    }

    private void button(GuiGraphics g, float x, float y, float w, float h, String label, boolean on, Runnable run) {
        frame(g, tab + ":" + label + x + "," + y, x, y, w, h, on);
        Ui.centered(g, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, run));
    }

    private float slider(GuiGraphics g, float x, float y, float w, String label, float value, float min, float max, Consumer<Float> set) {
        String shown = label.endsWith("(s)") ? String.format("%.0f s", value) : max == 1 || label.equals("Menu Scale") ? Math.round(value * 100) + "%" : String.format("%.1fx", value);
        Ui.text(g, label, x, y, 0xFFE8E0F8);
        Ui.text(g, shown, x + w - Ui.width(shown), y, 0xFFFFFFFF);
        float fill = (value - min) / (max - min) * w, ty = y + 13;
        Ui.fill(g, x, ty, w, 3, 2, 0xFF2C1C46);
        if (fill > 1) Ui.fill(g, x, ty, fill, 3, 2, accent());
        Ui.glow(g, x + fill - 4, ty - 2.5f, 8, 8, 4, accent());
        Ui.fill(g, x + fill - 4, ty - 2.5f, 8, 8, 4, 0xFFFFFFFF);
        sliders.add(new Slider(x, ty - 5, w, min, max, set));
        return y + 24;
    }

    private void icon(GuiGraphics g, int which, float x, float y) {
        int w = 0xFFFFFFFF, hole = 0xFF1A0A30;
        switch (which) {
            case 0 -> { Ui.fill(g, x, y + 6, 18, 8, 4, w); Ui.fill(g, x + 3, y + 2, 9, 9, 5, w); Ui.fill(g, x + 9, y + 4, 7, 7, 4, w); }
            case 1 -> { Ui.particle(g, x + 7, y + 9, 9, 1, w); Ui.particle(g, x + 15, y + 3, 5, 1, w); Ui.particle(g, x + 15, y + 14, 4, 1, w); }
            case 2 -> { Ui.fill(g, x + 1, y, 16, 16, 8, w); for (float[] d : new float[][] {{4,4},{9,2.5f},{12.5f,6},{4,9}}) Ui.fill(g, x + d[0], y + d[1], 3, 3, 2, hole); }
            case 3 -> { for (int i = 0; i < 8; i++) Ui.fill(g, x + 7 + (float) Math.cos(i * .785) * 7, y + 6 + (float) Math.sin(i * .785) * 7, 4, 4, 1, w);
                        Ui.fill(g, x + 3, y + 2, 12, 12, 6, w); Ui.fill(g, x + 6.5f, y + 5.5f, 5, 5, 3, hole); }
            case 5 -> Ui.centered(g, "$", x + 9, y + 5, w);
            default -> { Ui.fill(g, x + 1, y, 16, 16, 8, w); Ui.fill(g, x + 8, y + 3, 2.5f, 2.5f, 1, hole); Ui.fill(g, x + 8, y + 7, 2.5f, 6, 1, hole); }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear(); sliders.clear();
        // 130% exactly fits the window, so no setting can cut the menu off. Held still while a slider is dragged.
        if (dragging == null) scale = Math.min(width / VW, height / VH) * Math.max(.5f, Math.min(1.3f, Config.get.menuScale)) / 1.3f;
        ox = (width - VW * scale) / 2; oy = (height - VH * scale) / 2;
        mx = (mouseX - ox) / scale; my = (mouseY - oy) / scale;
        Ui.pixelScale = scale * (float) minecraft.getWindow().getGuiScale();
        Config c = Config.get;
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);

        panel(g, 22, 15, 129, 442);
        Ui.logo(g, "MQSQN'S", 86, 52, 0xFFEFE4FF, accent());
        Ui.logo(g, "SKIES", 86, 77, accent(), accent());
        for (int i = 0; i < TABS.length; i++) {
            final int t = i;
            float y = 128 + i * 52;
            if (tab == i) frame(g, "tab" + i, 29, y, 116, 29, true);
            icon(g, i, 39, y + 7);
            Ui.text(g, TABS[i], 72, y + 10, 0xFFFFFFFF);
            hits.add(new Hit(29, y, 116, 29, () -> { editing = -1; tab = t; scroll = 0; category = 0; query = ""; }));
        }
        boolean lists = tab < 2;
        panel(g, 153, 15, lists ? 470 : 666, 442);
        if (tab == 0) { skyList(g); skyPreview(g); }
        else if (tab == 1) { particleList(g); particlePreview(g); }
        else if (tab == 2) themes(g);
        else if (tab == 3) {
            Ui.text(g, "Settings", 172, 30, 0xFFFFFFFF);
            button(g, 172, 52, 200, 28, "Sky effects: " + (c.skies ? "ON" : "OFF"), c.skies, () -> c.skies = !c.skies);
            button(g, 172, 88, 200, 28, "Particles: " + (c.particles ? "ON" : "OFF"), c.particles, () -> c.particles = !c.particles);
            Ui.text(g, "Appearance", 172, 136, accent());
            float y = slider(g, 172, 156, 300, "Menu Scale", c.menuScale, .5f, 1.3f, v -> c.menuScale = Math.round(v * 10) / 10f);
            button(g, 172, y + 2, 140, 24, "Reset Scale", false, () -> c.menuScale = 1);
            slider(g, 172, y + 40, 300, "Menu Background Opacity", c.menuOpacity, 0, 1, v -> c.menuOpacity = v);
            button(g, 172, 290, 200, 28, "Reset all settings", false, () -> { Config.get = new Config(); selectedSky = Config.get.sky; });
        } else if (tab == 5) payments(g);
        else {
            Ui.logo(g, "MQSQN'S SKIES", 486, 90, 0xFFFFFFFF, accent());
            String[] about = {"A premium procedural sky and particle experience for Minecraft.", "Version 0.5.0", "Minecraft 1.21.11, Fabric", "Made by MQSQN", "Font: Poppins (SIL Open Font License)"};
            for (int i = 0; i < about.length; i++) Ui.centered(g, about[i], 486, 140 + i * 18, 0xFFE8E0F8);
        }
        g.pose().popMatrix();
        Alerts.draw(g, width, height);
    }

    private void header(GuiGraphics g, String hint, String[] cats) {
        Ui.fill(g, 159, 21, 388, 26, 8, alpha(accent(), .08f));
        Ui.outline(g, 159, 21, 388, 26, 8, alpha(accent(), .6f));
        Ui.outline(g, 168, 28, 9, 9, 5, 0xFFFFFFFF);
        Ui.fill(g, 175.5f, 35.5f, 3.5f, 3.5f, 1, 0xFFFFFFFF);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Ui.text(g, query.isEmpty() ? hint : query + (caret ? "|" : ""), 189, 30, query.isEmpty() ? 0xFFA08CC0 : 0xFFFFFFFF);
        button(g, 552, 21, 30, 26, "", category == cats.length, () -> { category = category == cats.length ? 0 : cats.length; scroll = 0; });
        Ui.particle(g, 567, 34, 10, 4, 0xFFFFFFFF);
        button(g, 587, 21, 30, 26, "X", false, this::onClose);
        float w = 458f / cats.length;
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            button(g, 159 + i * w, 55, w - 5, 24, cats[i], category == i, () -> { category = k; scroll = 0; });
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
            hits.add(new Hit(x, y, 86, 63, () -> selectedSky = s.id()));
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
            hits.add(new Hit(x, y, 108, 63, () -> selectedParticle = id));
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

    private void themes(GuiGraphics g) {
        Config c = Config.get;
        Ui.text(g, "Menu themes", 172, 30, 0xFFFFFFFF);
        for (int i = 0; i < THEMES.length; i++) {
            final int t = i;
            float x = 172 + (i % 5) * 127, y = 52 + (i / 5) * 92;
            int col = i == 12 ? java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 6000) / 6000f, .7f, 1f) : 0xFF000000 | ACCENTS[i];
            frame(g, "theme" + i, x, y, 119, 82, c.theme == i);
            Ui.fill(g, x + 6, y + 6, 107, 56, 5, i == 14 ? 0xFF000000 : 0xFF0D0518);
            Ui.fill(g, x + 11, y + 12, 34, 8, 4, col);
            Ui.outline(g, x + 50, y + 12, 56, 44, 4, col);
            Ui.fill(g, x + 11, y + 26, 30, 6, 3, alpha(col, .35f));
            Ui.fill(g, x + 11, y + 36, 30, 6, 3, alpha(col, .35f));
            Ui.fill(g, x + 56, y + 42, 44, 3, 2, col);
            Ui.centered(g, THEMES[i], x + 59.5f, y + 68, 0xFFFFFFFF);
            hits.add(new Hit(x, y, 119, 82, () -> c.theme = t));
        }
    }

    private static final String[] LIMITS = {"Sound from", "Popup from", "Enhanced from", "Epic from", "Legendary from"};
    private int editing = -1;
    private String typed = "";

    private double limit(int i) {
        Config c = Config.get;
        return new double[] {c.soundMin, c.popupMin, c.enhancedAt, c.epicAt, c.legendaryAt}[i];
    }
    private void commit() {
        double v = Payment.amount(typed);
        Config c = Config.get;
        if (v >= 0) switch (editing) {
            case 0 -> c.soundMin = v;
            case 1 -> c.popupMin = v;
            case 2 -> c.enhancedAt = v;
            case 3 -> c.epicAt = v;
            default -> c.legendaryAt = v;
        }
        editing = -1;
    }

    private float soundPicker(GuiGraphics g, float x, float y, String label, String value, Consumer<String> set) {
        Ui.text(g, label, x, y, 0xFFE8E0F8);
        String name = value.replace('_', ' ');
        if (name.length() > 20) name = name.substring(0, 20);
        button(g, x, y + 12, 24, 22, "<", false, () -> set.accept(Sounds.next(value, -1)));
        button(g, x + 28, y + 12, 146, 22, name, false, () -> Sounds.play(value, Config.get.volume, Config.get.pitch));
        button(g, x + 178, y + 12, 24, 22, ">", false, () -> set.accept(Sounds.next(value, 1)));
        return y + 42;
    }

    private void payments(GuiGraphics g) {
        Config c = Config.get;
        Ui.text(g, "Detection and sounds", 172, 30, accent());
        button(g, 172, 46, 202, 24, "Payment alerts: " + (c.payments ? "ON" : "OFF"), c.payments, () -> c.payments = !c.payments);
        float y = soundPicker(g, 172, 80, "Normal sound (click to hear)", c.sound, v -> c.sound = v);
        y = soundPicker(g, 172, y, "Big payment sound", c.bigSound, v -> c.bigSound = v);
        y = slider(g, 172, y, 202, "Volume", c.volume, 0, 1, v -> c.volume = v);
        y = slider(g, 172, y, 202, "Pitch", c.pitch, .5f, 2, v -> c.pitch = v);
        button(g, 172, y + 6, 202, 22, "Reload custom sounds", false, Sounds::refresh);
        Ui.text(g, "Put .ogg files in", 172, y + 36, 0xFFA08CC0);
        Ui.text(g, "config/mqsqnskies-sounds", 172, y + 47, 0xFFA08CC0);

        Ui.text(g, "Amounts (click, type, Enter)", 392, 30, accent());
        for (int i = 0; i < LIMITS.length; i++) {
            final int k = i;
            String value = editing == i ? typed + "|" : Payment.format(limit(i));
            button(g, 392, 46 + i * 30, 202, 24, LIMITS[i] + ": " + value, editing == i, () -> { editing = k; typed = ""; });
        }
        Ui.text(g, "Test (no real money)", 392, 206, accent());
        String me = minecraft.getUser().getName();
        double[] tests = {5e3, 5e6, 2.5e8, 2e9};
        for (int i = 0; i < tests.length; i++) {
            final double v = tests[i];
            button(g, 392 + (i % 2) * 103, 222 + (i / 2) * 28, 99, 24, Payment.format(v), false,
                () -> Alerts.handle(new Payment(me, v, Payment.format(v))));
        }

        Ui.text(g, "Popup", 612, 30, accent());
        button(g, 612, 46, 190, 24, "Big popup: " + (c.popup ? "ON" : "OFF"), c.popup, () -> c.popup = !c.popup);
        button(g, 612, 76, 190, 24, "Position: " + (c.popupTop ? "Top" : "Center"), false, () -> c.popupTop = !c.popupTop);
        float p = slider(g, 612, 110, 190, "Duration (s)", c.popupSeconds, 2, 12, v -> c.popupSeconds = Math.round(v));
        p = slider(g, 612, p, 190, "Scale", c.popupScale, .5f, 1.5f, v -> c.popupScale = v);
        p = slider(g, 612, p, 190, "Popup opacity", c.popupOpacity, .2f, 1, v -> c.popupOpacity = v);
        slider(g, 612, p, 190, "Particle intensity", c.popupParticles, 0, 2, v -> c.popupParticles = v);
    }

    private void drag(Slider s, double x) {
        float f = (float) Math.max(0, Math.min(1, (x - s.x()) / s.w()));
        s.set().accept(s.min() + f * (s.max() - s.min()));
    }
    private double localX(double x) { return (x - ox) / scale; }
    private double localY(double y) { return (y - oy) / scale; }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        double x = localX(e.x()), y = localY(e.y());
        for (Slider s : sliders)
            if (x >= s.x() - 5 && x <= s.x() + s.w() + 5 && y >= s.y() - 2 && y <= s.y() + 13) { dragging = s; drag(s, x); return true; }
        for (Hit h : hits)
            if (x >= h.x() && x < h.x() + h.w() && y >= h.y() && y < h.y() + h.h()) { h.run().run(); return true; }
        return super.mouseClicked(e, doubled);
    }
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging != null) { drag(dragging, localX(e.x())); return true; }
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
        if (editing >= 0) {
            String ch = Character.toString(e.codepoint());
            if (ch.matches("[0-9.,kKmMbB]") && typed.length() < 14) typed += ch;
            return true;
        }
        if (tab < 2 && query.length() < 30) { query += Character.toString(e.codepoint()); scroll = 0; return true; }
        return false;
    }
    @Override
    public boolean keyPressed(KeyEvent e) {
        if (editing >= 0) {
            if (e.key() == 257 || e.key() == 335) { commit(); return true; }
            if (e.key() == 256) { editing = -1; return true; }
            if (e.key() == 259 && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
            return true;
        }
        if (e.key() == 259 && !query.isEmpty()) { query = query.substring(0, query.length() - 1); return true; }
        return super.keyPressed(e);
    }
    @Override
    public void removed() { Config.save(); }
    @Override
    public boolean isPauseScreen() { return false; }
}
