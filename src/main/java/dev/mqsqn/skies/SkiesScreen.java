package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class SkiesScreen extends Screen {
    private static final String[] TABS = {"Skies", "Particles", "Themes", "Settings", "About"};
    private static final String[] THEMES = {"Purple","Blue","Cyan","Pink","Red","Green","Emerald","Gold","Orange","White","Dark Grey","Midnight","Rainbow","Cyberpunk","AMOLED Black"};
    private static final int[] ACCENTS = {0x9B30FF,0x2F6BFF,0x20C8E8,0xFF3FA4,0xE83344,0x44C83C,0x12A877,0xE8B72A,0xFF7A1F,0xD8D8E4,0x7A7A86,0x4A52B8,0,0xF5E236,0x8A2BE2};

    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private record Slider(int x, int y, int w, float min, float max, Consumer<Float> set) {}
    private final List<Hit> hits = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private Slider dragging;
    private EditBox search;
    private static int tab = 0;
    private int scroll, maxScroll, category;
    private String editing;

    public SkiesScreen() { super(Component.literal("MQSQN'S SKIES")); }

    @Override
    protected void init() {
        search = new EditBox(font, 96, 10, Math.max(80, width - 96 - 150 - 10), 16, Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        search.setResponder(s -> scroll = 0);
        addRenderableWidget(search);
    }

    private int accent() {
        if (Config.get.theme == 12) return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 6000) / 6000f, .7f, 1f);
        return 0xFF000000 | ACCENTS[Math.floorMod(Config.get.theme, ACCENTS.length)];
    }
    private int panel() { return Config.get.theme == 14 ? 0xE8000000 : 0xD0100818; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {} // keep the live sky visible

    private void box(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x + 1, y, x + w - 1, y + h, fill);
        g.fill(x, y + 1, x + 1, y + h - 1, fill);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, fill);
        g.fill(x + 1, y, x + w - 1, y + 1, border); g.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        g.fill(x, y + 1, x + 1, y + h - 1, border); g.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean on, int mx, int my, Runnable run) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        int a = accent();
        box(g, x, y, w, h, on ? (a & 0xFFFFFF) | 0x90000000 : hover ? (a & 0xFFFFFF) | 0x40000000 : panel(), on || hover ? a : (a & 0xFFFFFF) | 0x60000000);
        g.drawString(font, font.plainSubstrByWidth(label, w - 6), x + 4, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, run));
    }

    private int slider(GuiGraphics g, int x, int y, int w, String label, float value, float min, float max, Consumer<Float> set) {
        g.drawString(font, label + "  " + String.format("%.2f", value), x, y, 0xFFFFFFFF);
        int fill = Math.round((value - min) / (max - min) * w);
        g.fill(x, y + 12, x + w, y + 15, 0xFF2A2036);
        g.fill(x, y + 12, x + fill, y + 15, accent());
        g.fill(x + fill - 2, y + 10, x + fill + 2, y + 17, 0xFFFFFFFF);
        sliders.add(new Slider(x, y + 9, w, min, max, set));
        return y + 22;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        hits.clear(); sliders.clear();
        Config c = Config.get;
        box(g, 4, 4, 86, height - 8, panel(), accent());
        g.drawString(font, "MQSQN'S", 14, 12, accent());
        g.drawString(font, "SKIES", 14, 23, 0xFFFFFFFF);
        String[] icons = {"☁ ", "✦ ", "◐ ", "⚙ ", "ℹ "};
        for (int i = 0; i < TABS.length; i++) {
            final int t = i;
            button(g, 9, 42 + i * 22, 76, 18, icons[i] + TABS[i], tab == i, mx, my, () -> { tab = t; scroll = 0; category = 0; search.setValue(""); });
        }
        search.visible = tab < 2;
        int rightW = 150, gx = 96, gw = width - gx - rightW - 10;
        box(g, gx - 2, 4, gw + 4, height - 8, panel(), accent());
        if (tab == 0) skies(g, mx, my, gx, gw, rightW);
        else if (tab == 1) particles(g, mx, my, gx, gw, rightW);
        else if (tab == 2) {
            for (int i = 0; i < THEMES.length; i++) {
                final int t = i;
                int x = gx + 4 + (i % 2) * 112, y = 12 + (i / 2) * 22;
                button(g, x, y, 108, 19, "   " + THEMES[i], c.theme == i, mx, my, () -> c.theme = t);
                g.fill(x + 4, y + 6, x + 11, y + 13, i == 12 ? accent() : 0xFF000000 | ACCENTS[i]);
            }
        } else if (tab == 3) {
            button(g, gx + 6, 14, 150, 18, "Sky effects: " + (c.skies ? "ON" : "OFF"), c.skies, mx, my, () -> c.skies = !c.skies);
            button(g, gx + 6, 38, 150, 18, "Particles: " + (c.particles ? "ON" : "OFF"), c.particles, mx, my, () -> c.particles = !c.particles);
            button(g, gx + 6, 72, 150, 18, "Reset all settings", false, mx, my, () -> Config.get = new Config());
        } else {
            String[] about = {"MQSQN'S SKIES 0.1.0", "Procedural skies and particles", "Minecraft 1.21.11, Fabric", "By MQSQN"};
            for (int i = 0; i < about.length; i++) g.drawString(font, about[i], gx + 8, 14 + i * 14, i == 0 ? accent() : 0xFFFFFFFF);
        }
        super.render(g, mx, my, delta);
    }

    private int filters(GuiGraphics g, int mx, int my, int gx, int gw, String[] cats) {
        int w = gw / cats.length;
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            button(g, gx + i * w, 30, w - 2, 16, cats[i], category == i, mx, my, () -> { category = k; scroll = 0; });
        }
        return 50;
    }
    private boolean matches(String name) { return name.toLowerCase().contains(search.getValue().toLowerCase()); }

    private void skies(GuiGraphics g, int mx, int my, int gx, int gw, int rw) {
        Config c = Config.get;
        String[] cats = {"All", "Normal", "Neon", "Galaxy", "Special", "♥"};
        int top = filters(g, mx, my, gx, gw, cats), cols = Math.max(1, gw / 76), cw = gw / cols;
        List<Catalog.Sky> list = new ArrayList<>();
        for (Catalog.Sky s : Catalog.SKIES)
            if (matches(s.name()) && (category == 0 || category == 5 && c.favorites.contains(s.id()) || s.category().equals(cats[category]))) list.add(s);
        int rows = (height - top - 8) / 40;
        maxScroll = Math.max(0, (list.size() + cols - 1) / cols - rows);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            Catalog.Sky s = list.get(i);
            int x = gx + (i % cols) * cw, y = top + (i / cols - scroll) * 40;
            button(g, x, y, cw - 3, 37, "", c.sky == s.id(), mx, my, () -> c.sky = s.id());
            g.fillGradient(x + 2, y + 2, x + cw - 5, y + 24, s.swatch(), 0xFF0A0614);
            g.drawString(font, font.plainSubstrByWidth(s.name(), cw - 8), x + 3, y + 27, 0xFFFFFFFF);
        }
        int rx = width - rw - 4, sw = rw - 16, x = rx + 8;
        box(g, rx, 4, rw, height - 8, panel(), accent());
        Catalog.Sky sel = Catalog.SKIES[Math.floorMod(c.sky, Catalog.SKIES.length)];
        g.drawString(font, sel.name(), x, 10, accent());
        button(g, x, 22, 66, 15, c.favorites.contains(sel.id()) ? "♥ Saved" : "♡ Favorite", false, mx, my,
            () -> { if (!c.favorites.remove(sel.id())) c.favorites.add(sel.id()); });
        button(g, x + 70, 22, 64, 15, "Random", false, mx, my, () -> c.sky = 1 + new Random().nextInt(Catalog.SKIES.length - 1));
        if (sel.id() == 0) return;
        Config.SkyOpts o = c.opts();
        int y = slider(g, x, 42, sw, "Speed", o.speed, 0, 3, v -> o.speed = v);
        y = slider(g, x, y, sw, "Brightness", o.brightness, .2f, 2, v -> o.brightness = v);
        y = slider(g, x, y, sw, "Opacity", o.opacity, 0, 1, v -> o.opacity = v);
        y = slider(g, x, y, sw, "Glow", o.glow, 0, 1, v -> o.glow = v);
        if (sel.waves()) {
            y = slider(g, x, y, sw, "Wave count", o.count, 0, 1, v -> o.count = v);
            y = slider(g, x, y, sw, "Thickness", o.thickness, 0, 1, v -> o.thickness = v);
        }
        button(g, x, y + 2, sw, 14, "Direction: " + (o.reverse ? "Reverse" : "Forward"), false, mx, my, () -> o.reverse = !o.reverse);
    }

    private void particles(GuiGraphics g, int mx, int my, int gx, int gw, int rw) {
        Config c = Config.get;
        String[] cats = {"All", "Cosmic", "Magical", "Nature", "Neon", "Active"};
        int top = filters(g, mx, my, gx, gw, cats), cols = Math.max(1, gw / 104), cw = gw / cols;
        List<Catalog.Particle> list = new ArrayList<>();
        for (Catalog.Particle p : Catalog.PARTICLES)
            if (matches(p.name()) && (category == 0 || category == 5 && c.active.containsKey(p.name()) || p.category().equals(cats[category]))) list.add(p);
        int rows = (height - top - 8) / 20;
        maxScroll = Math.max(0, (list.size() + cols - 1) / cols - rows);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            Catalog.Particle p = list.get(i);
            int x = gx + (i % cols) * cw, y = top + (i / cols - scroll) * 20;
            boolean on = c.active.containsKey(p.name());
            // click: enable and edit; click the one being edited again to remove it
            button(g, x, y, cw - 3, 18, "   " + p.name(), on, mx, my, () -> {
                if (on && p.name().equals(editing)) { c.active.remove(p.name()); editing = null; }
                else { c.active.computeIfAbsent(p.name(), k -> new Config.PartOpts()); editing = p.name(); }
            });
            g.fill(x + 4, y + 6, x + 10, y + 12, 0xFF000000 | p.color());
        }
        int rx = width - rw - 4, sw = rw - 16, x = rx + 8;
        box(g, rx, 4, rw, height - 8, panel(), accent());
        int y = slider(g, x, 10, sw, "Master amount", c.master, 0, 1, v -> c.master = v);
        g.drawString(font, "Active: " + c.active.size(), x, y, 0xFFB0A8C0);
        Config.PartOpts o = editing == null ? null : c.active.get(editing);
        if (o == null) return;
        g.drawString(font, font.plainSubstrByWidth(editing, sw), x, y + 14, accent());
        y = slider(g, x, y + 28, sw, "Amount", o.intensity, 0, 1, v -> o.intensity = v);
        y = slider(g, x, y, sw, "Size", o.size, .25f, 3, v -> o.size = v);
        y = slider(g, x, y, sw, "Speed", o.speed, 0, 3, v -> o.speed = v);
        y = slider(g, x, y, sw, "Opacity", o.opacity, 0, 1, v -> o.opacity = v);
        button(g, x, y, sw, 15, "Rainbow: " + (o.rainbow ? "ON" : "OFF"), o.rainbow, mx, my, () -> o.rainbow = !o.rainbow);
    }

    private void drag(Slider s, double mx) {
        float f = (float) Math.max(0, Math.min(1, (mx - s.x()) / s.w()));
        s.set().accept(s.min() + f * (s.max() - s.min()));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        double mx = e.x(), my = e.y();
        for (Slider s : sliders)
            if (mx >= s.x() - 3 && mx <= s.x() + s.w() + 3 && my >= s.y() && my <= s.y() + 10) { dragging = s; drag(s, mx); return true; }
        for (Hit h : hits)
            if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) { h.run().run(); return true; }
        return super.mouseClicked(e, doubled);
    }
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging != null) { drag(dragging, e.x()); return true; }
        return super.mouseDragged(e, dx, dy);
    }
    @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragging = null; return super.mouseReleased(e); }
    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(sy)));
        return true;
    }
    @Override
    public void removed() { Config.save(); }
    @Override
    public boolean isPauseScreen() { return false; }
}
