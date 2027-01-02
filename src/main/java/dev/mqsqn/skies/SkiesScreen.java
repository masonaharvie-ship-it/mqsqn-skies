package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.CloudStatus;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;

public class SkiesScreen extends Screen {
    // Layout is the 1672x941 reference at half size, scaled to fit any window.
    private static final float VW = 836, VH = 470;
    private static final String[] TABS = {"Skies", "Particles", "Themes", "Sounds", "Payment Alerts", "Settings", "Spotify Lyrics", "Now Playing", "About", "Block Overlays", "Emotes", "Home", "Visuals", "Effects", "Presets", "Performance", "Quick settings", "Profile"};
    private static final String[] NAV = {"Home", "Skies", "Particles", "Block Overlays", "Emotes", "Sounds", "HUD", "Settings", "About"};
    private static final int[][] GROUPS = {{11, 17}, {0, 14, 13, 2}, {1}, {9}, {10}, {3, 4}, {6, 7}, {5, 15, 16}, {8}}; // tabs under each entry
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
    private static int tab = 11;
    private int scroll, maxScroll, lastScroll, category, selectedSky, selectedParticle, selectedTheme, page;
    private String query = "", typed = "", hovered = "", hoverNow = "";
    private boolean editing;
    private float scale = 1, ox, oy, mx, my, step, slide = 1, open;
    private float clickX, clickY;
    private long lastFrame = System.nanoTime(), clickedAt, picked, closingAt;
    private Themes.Theme previous;
    private int previousId;
    private float fade = 1;
    private boolean minimized;
    private static final int LAVENDER = UiTheme.MUTED, BRIGHT = 0xFFFFFFFF;

    public SkiesScreen() {
        super(Component.literal("MQSQN'S SKIES"));
        selectedSky = Math.floorMod(Config.get.sky, Catalog.SKIES.length);
        selectedTheme = current();
        thumb.thickness = .8f;
        Sounds.ui(Sounds.OPEN);
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection != null) connection.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
    }

    private static int trying = -1; // theme being previewed but not applied
    static int current() {
        Config c = Config.get;
        if (trying >= 0) return trying;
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

    /** Neutral glass look. Applying or previewing a menu theme switches to that theme. */
    private static boolean glass() { return Config.get.glass && trying < 0; }

    private int accent() {
        if (glass()) return UiTheme.accent();
        int now = theme().accent();
        return 0xFF000000 | (previous == null ? now : Themes.mix(previous.accent(), now, fade));
    }
    private static int alpha(int color, float a) { return Themes.rgb(color, a); }

    private void panel(GuiGraphics g, float x, float y, float w, float h) {
        float k = Math.max(0, Math.min(1, Config.get.menuOpacity));
        UiTheme.box(g, x, y, w, h, 13, alpha(UiTheme.PANEL, .6f + .36f * k), accent(), 1);
    }

    private void title(GuiGraphics g, String text, float x, float y, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        Ui.text(g, text, 0, 0, color);
        g.pose().popMatrix();
    }

    private void logo(GuiGraphics g, float x, float y, float w, float h) {
        Config c = Config.get;
        float t = (float) ((System.nanoTime() / 1.0e9) % 3600);
        int glow = theme().name().equals("Holographic") ? java.awt.Color.HSBtoRGB(t * .08f, .7f, 1) : accent();
        float k = c.logoGlow * (c.logoPulse ? .85f + .15f * (float) Math.sin(t * 1.8f) : 1);
        if (k > .02f) Art.draw(g, "logo_glow", 480, 240, x, y, w, h, alpha(glow, k));
        Art.draw(g, "logo_core", 480, 240, x, y, w, h, 0xFFFFFFFF);
    }

    private static int group(int id) {
        for (int i = 0; i < GROUPS.length; i++) for (int n : GROUPS[i]) if (n == id) return i;
        return 0;
    }

    private void go(int n) {
        if (tab == n) return;
        tab = n; trying = -1; scroll = 0; category = 0; page = 0; query = ""; editing = false; slide = 0;
        Sounds.ui(Sounds.TAB);
    }

    /** Buttons above the panel for entries that hold more than one page. */
    private void subTabs(GuiGraphics g) {
        int[] pages = GROUPS[group(tab)];
        if (pages.length < 2) return;
        for (int i = 0; i < pages.length; i++) {
            final int n = pages[i];
            String label = n == 0 ? "All skies" : n == 13 ? "Effects" : n == 2 ? "Menu themes" : TABS[n];
            button(g, 153 + i * 106, tab == 2 ? 9 : -11, 100, 21, label, tab == n, () -> go(n));
        }
    }

    private String money() {
        var board = minecraft.level.getScoreboard();
        var side = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (side != null) for (var entry : board.listPlayerScores(side)) {
            String line = PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName()).getString();
            String found = Money.read(line);
            if (found != null) return found;
        }
        return "Not shown";
    }

    private int stat(Identifier id) { return minecraft.player.getStats().getValue(Stats.CUSTOM.get(id)); }

    // ---- Home screen: every number is the 1672x941 reference divided by two ----
    private static final String[] ACTS = {"Griddy", "Floss", "Dab", "Renegade"};
    private int act; // 0 idle, 1 walking in place, 2+ an emote
    private long actStart;
    private float turn = 22, frameDt;

    private void box(GuiGraphics g, float x, float y, float w, float h, float r, int fill) {
        UiTheme.box(g, x, y, w, h, r, fill, accent(), 1);
    }

    private boolean over(String key, float x, float y, float w, float h) {
        boolean o = mx >= x && mx < x + w && my >= y && my < y + h;
        if (o) hoverNow = key;
        return o;
    }

    private void label(GuiGraphics g, String s, float x, float cy, float size, int color) {
        title(g, s, x, cy - 4.5f * size, size, color);
    }
    private void middle(GuiGraphics g, String s, float cx, float cy, float size, int color) {
        label(g, s, cx - Ui.width(s) * size / 2, cy, size, color);
    }
    private static void image(GuiGraphics g, String name, int tw, int th, float x, float y) {
        Art.draw(g, name, tw, th, x, y, tw / 2f, th / 2f, 0xFFFFFFFF);
    }

    private void aura(GuiGraphics g, String layer) {
        float pulse = .88f + .12f * (float) Math.sin(System.nanoTime() / 5.0e8);
        Art.draw(g, layer, 340, 440, 235, 75, 170, 220, alpha(Themes.mix(accent(), 0xFFFFFF, .12f), pulse));
    }

    private void character(GuiGraphics g) {
        if (wideModel == null) {
            wideModel = new PlayerModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slimModel = new PlayerModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        var skin = minecraft.player.getSkin();
        PlayerModel model = skin.model() == PlayerModelType.SLIM ? slimModel : wideModel;
        model.resetPose();
        float t = (System.nanoTime() - actStart) / 1.0e9f, in = Math.min(1, t * 4);
        if (act == 1) {
            float swing = (float) Math.sin(t * 6) * .7f * in;
            model.rightLeg.xRot = swing; model.leftLeg.xRot = -swing;
            model.rightArm.xRot = -swing; model.leftArm.xRot = swing;
        } else if (act > 1) {
            Dances.Dance d = Emotes.find(ACTS[act - 2]);
            if (d != null) Emotes.blend(model, Dances.sample(d, t * d.bpm() / 60, true), in);
        }
        if (act > 0) turn = (turn + frameDt * 45) % 360;
        else turn += (((22 - turn) % 360 + 540) % 360 - 180) * step * .5f;

        // this call ignores the 2D transform, so convert the box to screen units
        float zoom = Ui.pixelScale / (float) minecraft.getWindow().getGuiScale();
        int x0 = Math.round(ox + 240 * zoom), y0 = Math.round(oy + 76 * zoom);
        int x1 = Math.round(ox + 400 * zoom), y1 = Math.round(oy + 296 * zoom);
        aura(g, "home_aura_back");
        if (Ui.fade > .6f) g.submitSkinRenderState(model, skin.body().texturePath(), (y1 - y0) / 2.44f, -5, turn, -1.0625f, x0, y0, x1, y1);
        aura(g, "home_aura_front");
        hits.add(new Hit(240, 85, 160, 205, () -> {
            act = (act + 1) % (ACTS.length + 2);
            actStart = System.nanoTime();
        }));
    }

    private void sidebar(GuiGraphics g) {
        box(g, 64.5f, 70.5f, 143, 332, 14, 0xD9170A2E);
        image(g, "home_logo", 256, 182, 73, 39);
        String[] icons = {"home", "skies", "particles", "overlays", "emotes", "sounds", "hud", "settings", "about"};
        int current = group(tab);
        float marker = ease("marker", 146 + current * 23);
        UiTheme.box(g, 83.5f, marker - 10, 105, 20, 6, alpha(Themes.mix(accent(), 0x000000, .3f), .85f), accent(), 1);
        for (int q = 0; q < NAV.length; q++) {
            final int n = GROUPS[q][0], k = q;
            float y = 146 + q * 23;
            float lit = ease("navc" + q, over("nav" + q, 83.5f, y - 10, 105, 20) ? 1 : 0);
            if (current != q && lit > .02f) Ui.fill(g, 83.5f, y - 10, 105, 20, 6, alpha(accent(), .28f * lit));
            Art.draw(g, "home_i_" + icons[q], 44, 42, 90 + lit, y - 7.2f, 15, 14.3f, BRIGHT);
            label(g, NAV[q], 112 + lit, y, .88f, BRIGHT);
            hits.add(new Hit(83.5f, y - 10, 105, 20, () -> { if (group(tab) != k || k == 0) go(n); }));
        }
        boolean hot = over("tiktok", 77.5f, 362, 118.5f, 35);
        box(g, 77.5f, 362, 118.5f, 35, 9, hot ? 0xCC3A1670 : 0x99230C48);
        image(g, "home_tiktok", 54, 56, 85.5f, 365.5f);
        label(g, "TikTok", 123.5f, 373, .96f, BRIGHT);
        label(g, "@mqsqn.alt", 123.5f, 385.5f, .84f, LAVENDER);
        label(g, "\u203A", 184, 379, 2.6f, BRIGHT);
        hits.add(new Hit(77.5f, 362, 118.5f, 35, () -> openLink("https://www.tiktok.com/@mqsqn.alt")));
    }

    private void windowButtons(GuiGraphics g) {
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? 704.5f : 742.5f;
            boolean hot = over("window" + i, x, 38, 28, 26.5f);
            box(g, x, 38, 28, 26.5f, 8, hot ? 0xE63A1670 : 0xCC1B0A36);
            if (i == 0) Ui.fill(g, x + 9, 50.5f, 10, 2, 1, BRIGHT);
            else for (int k = -1; k <= 1; k += 2) {
                g.pose().pushMatrix();
                g.pose().translate(x + 14, 51.25f);
                g.pose().rotate(k * .7854f);
                Ui.fill(g, -7, -1, 14, 2, 1, BRIGHT);
                g.pose().popMatrix();
            }
        }
        hits.add(new Hit(704.5f, 38, 28, 26.5f, () -> minimized = true));
        hits.add(new Hit(742.5f, 38, 28, 26.5f, this::onClose));
    }

    private void home(GuiGraphics g) {
        if (minecraft.player == null) return;
        String name = minecraft.getUser().getName();
        box(g, 217.5f, 71, 384.5f, 228, 13, 0x99180933);
        character(g);

        image(g, "home_crown", 120, 96, 476.5f, 98);
        String hello = "Hello " + name;
        float size = Math.min(2.5f, 165f / Math.max(1, Ui.width(hello)));
        middle(g, hello, 506.5f, 174.5f, size, BRIGHT);
        middle(g, hello, 506.9f, 174.5f, size, BRIGHT); // second pass thickens the heading
        float left = 506.5f - (Ui.width("Welcome to ") + Ui.width("MQSQN") + Ui.width(" Client")) * 1.29f / 2;
        String[] welcome = {"Welcome to ", "MQSQN", " Client"};
        for (int i = 0; i < 3; i++) {
            label(g, welcome[i], left, 199, 1.29f, i == 1 ? 0xFFC45CFF : BRIGHT);
            left += Ui.width(welcome[i]) * 1.29f;
        }
        Ui.fill(g, 422.5f, 222, 165, 1.2f, 0, 0xCCB35CFF);
        middle(g, "PLAY  \u2022  CUSTOMIZE  \u2022  ENJOY", 506.5f, 238.5f, 1.05f, 0xFFE9DCFF);

        box(g, 609.5f, 71.5f, 168.5f, 225, 13, 0xD9170A2E);
        image(g, "home_i_player", 42, 42, 623, 82);
        label(g, "Stats", 651.5f, 92.5f, 1.27f, BRIGHT);
        for (float y : new float[] {108, 173, 213.5f}) Ui.fill(g, 622.5f, y, 141.5f, .8f, 0, 0x808F55CC);
        box(g, 624, 115, 55.5f, 53.5f, 7, 0xFF1B0A36);
        face(g, name, 628, 118, 47.6f);
        label(g, name, 688.5f, 136, Math.min(1.23f, 80f / Math.max(1, Ui.width(name))), BRIGHT);
        image(g, "home_dollar", 40, 58, 625, 178.5f);
        label(g, "Balance", 656.5f, 185, .92f, 0xFFD9C8F5);
        String money = money();
        label(g, money, 656.5f, 199.5f, Math.min(1.5f, 108f / Math.max(1, Ui.width(money))), BRIGHT);
        int minutes = stat(Stats.PLAY_TIME) / 20 / 60;
        String[][] stats = {{"playtime", "Playtime", minutes / 60 + "h " + minutes % 60 + "m"},
            {"kills", "Kills", String.format(java.util.Locale.US, "%,d", stat(Stats.PLAYER_KILLS))},
            {"deaths", "Deaths", String.format(java.util.Locale.US, "%,d", stat(Stats.DEATHS))}};
        float[] rows = {228.5f, 250.5f, 272.5f};
        for (int i = 0; i < 3; i++) {
            image(g, "home_i_" + stats[i][0], 38, 38, 624.5f, rows[i] - 9.5f);
            label(g, stats[i][1], 656.5f, rows[i], .92f, 0xFFD9C8F5);
            label(g, stats[i][2], 763.5f - Ui.width(stats[i][2]) * 1.03f, rows[i] + .5f, 1.03f, BRIGHT);
        }

        cards(g);
    }

    private void face(GuiGraphics g, String name, float x, float y, float size) {
        int[] face = Skins.face(name);
        float p = size / 8;
        if (face.length == 64) for (int i = 0; i < 64; i++) Ui.fill(g, x + (i % 8) * p, y + (i / 8) * p, p + .2f, p + .2f, 0, face[i]);
    }

    private String ping() {
        var connection = minecraft.getConnection();
        var info = connection == null || minecraft.player == null ? null : connection.getPlayerInfo(minecraft.player.getUUID());
        return info == null ? "\u2014" : info.getLatency() + " ms";
    }

    private String playtime() {
        int minutes = stat(Stats.PLAY_TIME) / 20 / 60;
        return minutes / 60 + "h " + minutes % 60 + "m";
    }

    /** The four shortcuts under the character. */
    private void cards(GuiGraphics g) {
        String[] titles = {"Visual Presets", "Performance", "Quick Settings", "Player Profile"};
        String[] notes = {"Favorite skies", minecraft.getFps() + " FPS  \u00b7  " + ping(), "Toggle features", "Your stats"};
        int[] pages = {14, 15, 16, 17};
        float[][] at = {{217.5f, 124.5f, 221.5f, 278.5f}, {350, 125, 354, 413}, {483.5f, 131, 487.5f, 548}, {623.5f, 151, 627.5f, 697}};
        int[] art = {235, 235, 247, 286};
        for (int i = 0; i < 4; i++) {
            float[] a = at[i];
            final int page = pages[i];
            float lift = ease("card" + i, over("card" + i, a[0], 308.5f, a[1], 91.5f) ? 1 : 0);
            g.pose().pushMatrix();
            g.pose().translate(0, -3 * lift);
            box(g, a[0], 308.5f, a[1], 91.5f, 10, alpha(Themes.mix(0x160930, accent(), .22f * lift), .92f));
            image(g, "home_c" + (i + 1), art[i], 98, a[2], 311.5f);
            if (lift > .02f) Ui.outline(g, a[0] - 1.5f, 307, a[1] + 3, 94.5f, 11, alpha(0xFFFFFF, .55f * lift));
            middle(g, titles[i], a[3], 372, .98f, BRIGHT);
            middle(g, notes[i], a[3], 386.5f, .82f, LAVENDER);
            label(g, "\u203A", a[0] + a[1] - 12 + 2 * lift, 379, 2.6f, 0xFFD58CFF);
            g.pose().popMatrix();
            hits.add(new Hit(a[0], 308.5f, a[1], 91.5f, () -> go(page)));
        }
    }

    private void heading(GuiGraphics g, String text, String note) {
        title(g, text, 172, 28, 1.5f, BRIGHT);
        Ui.text(g, note, 172, 46, LAVENDER);
    }

    /** Favourite skies, one click to use. */
    private void presets(GuiGraphics g) {
        Config c = Config.get;
        heading(g, "Visual Presets", c.favorites.isEmpty() ? "Add favorites in All skies. Until then, here are some to try."
            : "Your favorite skies. Click one to use it.");
        List<Catalog.Sky> list = new ArrayList<>();
        for (Catalog.Sky s : Catalog.SKIES)
            if (s != null && s.id() > 0 && (c.favorites.isEmpty() ? list.size() < 15 : c.favorites.contains(s.id()))) list.add(s);
        int cols = 5, rows = 3;
        maxScroll = Math.max(0, (list.size() + cols - 1) / cols - rows);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            Catalog.Sky s = list.get(i);
            float x = 167 + (i % cols) * 128, y = 66 + (i / cols - scroll) * 112;
            frame(g, "preset" + s.id(), x, y, 122, 104, c.sky == s.id() && c.skies);
            if (Ui.fade > .6f) Ui.sky(g, x + 4, y + 4, 114, 76, s.id(), thumb, 1);
            String n = s.name();
            while (n.length() > 1 && Ui.width(n) > 114) n = n.substring(0, n.length() - 1);
            Ui.centered(g, n, x + 61, y + 87, BRIGHT);
            hits.add(new Hit(x, y, 122, 104, () -> { c.sky = s.id(); c.skies = true; selectedSky = s.id(); Sounds.ui(Sounds.SELECT); }));
        }
        button(g, 172, 418, 150, 26, "All skies", false, () -> go(0));
    }

    private void performance(GuiGraphics g) {
        Config c = Config.get;
        heading(g, "Performance", "Live readings from your game.");
        Runtime run = Runtime.getRuntime();
        int limit = minecraft.options.framerateLimit().get();
        String[][] tiles = {{"FPS", "" + minecraft.getFps()}, {"Ping", ping()},
            {"Memory", (run.totalMemory() - run.freeMemory() >> 20) + " / " + (run.maxMemory() >> 20) + " MB"},
            {"Render distance", minecraft.options.renderDistance().get() + " chunks"},
            {"FPS limit", limit >= 260 ? "Unlimited" : "" + limit},
            {"VSync", onOff(minecraft.options.enableVsync().get())}};
        for (int i = 0; i < tiles.length; i++) {
            float x = 172 + (i % 3) * 213, y = 68 + (i / 3) * 78;
            UiTheme.box(g, x, y, 202, 68, 10, 0x99230C48, accent(), .7f);
            Ui.text(g, tiles[i][0], x + 12, y + 12, LAVENDER);
            title(g, tiles[i][1], x + 12, y + 32, 1.8f, BRIGHT);
        }
        Ui.text(g, "Settings that affect performance", 172, 240, LAVENDER);
        flag(g, 172, 258, "Sky effects", c.skies, () -> c.skies = !c.skies);
        flag(g, 500, 258, "World particles", c.particles, () -> c.particles = !c.particles);
        button(g, 172, 294, 300, 26, "World effects settings", false, () -> go(13));
        button(g, 500, 294, 300, 26, "Particle settings", false, () -> go(1));
        button(g, 172, 330, 300, 26, "All quick toggles", false, () -> go(16));
        button(g, 500, 330, 300, 26, "Mod settings", false, () -> go(5));
    }

    /** The same switches as on their own pages, gathered in one place. */
    private void quick(GuiGraphics g) {
        Config c = Config.get;
        heading(g, "Quick Settings", "These are the same switches used on each feature page.");
        float a = 172, b = 500;
        flag(g, a, 68, "Sky effects", c.skies, () -> c.skies = !c.skies);
        flag(g, b, 68, "World particles", c.particles, () -> c.particles = !c.particles);
        for (int i = 0; i < FX_NAMES.length; i++) {
            Fx.Opt o = opt(i);
            flag(g, i % 2 == 0 ? a : b, 102 + (i / 2) * 34, FX_NAMES[i], o.on, () -> o.on = !o.on);
        }
        flag(g, a, 204, "Block overlay", c.overlay.enabled, () -> c.overlay.enabled = !c.overlay.enabled);
        flag(g, b, 204, "Water puddles", c.puddle.enabled, () -> c.puddle.enabled = !c.puddle.enabled);
        flag(g, a, 238, "Now Playing card", c.card.enabled, () -> c.card.enabled = !c.card.enabled);
        flag(g, b, 238, "Sky lyrics", c.lyrics.enabled, () -> c.lyrics.enabled = !c.lyrics.enabled);
        flag(g, a, 272, "Payment alerts", c.payments, () -> c.payments = !c.payments);
        flag(g, b, 272, "Emote particles", c.dances.particles, () -> c.dances.particles = !c.dances.particles);
    }

    private void profile(GuiGraphics g) {
        if (minecraft.player == null) return;
        heading(g, "Player Profile", "Your details and stats.");
        String name = minecraft.getUser().getName();
        UiTheme.box(g, 172, 68, 200, 240, 12, 0x99230C48, accent(), .7f);
        face(g, name, 212, 92, 120);
        title(g, name, 272 - Ui.width(name) * .75f, 232, 1.5f, BRIGHT);
        var server = minecraft.getCurrentServer();
        Ui.centered(g, server == null ? "Singleplayer" : server.ip, 272, 266, LAVENDER);
        String[][] rows = {{"IGN", name}, {"Balance", money()}, {"Playtime", playtime()},
            {"Kills", "" + stat(Stats.PLAYER_KILLS)}, {"Deaths", "" + stat(Stats.DEATHS)}, {"Ping", ping()}};
        for (int i = 0; i < rows.length; i++) {
            float y = 68 + i * 40;
            UiTheme.box(g, 388, y, 412, 34, 8, 0x99230C48, accent(), .45f);
            Ui.text(g, rows[i][0], 402, y + 13, LAVENDER);
            Ui.text(g, rows[i][1], 786 - Ui.width(rows[i][1]), y + 13, i == 1 ? 0xFF6BF29A : BRIGHT);
        }
    }

    private static final String[] FX_NAMES = {"Reflection FX", "Particle Overdrive", "Glow Blocks", "Magic Particles", "Shader Depth", "Ender Particles"};
    private static final int[] FX_COLORS = {0x9B5CFF, 0xB06CFF, 0xE14DFF, 0x4DD8FF, 0xFF5C9D, 0x5CFFB0, 0xFFB04D, 0xFFFFFF};
    private int effect;

    private static Fx.Opt opt(int i) {
        Fx.Settings s = Config.get.fx;
        return switch (i) { case 0 -> s.reflect; case 1 -> s.crystals; case 2 -> s.glow; case 3 -> s.magic; case 4 -> s.shader; default -> s.ender; };
    }

    /** A small moving picture of each effect, in its own colour. */
    private void fxPreview(GuiGraphics g, int i, float x, float y, float w, float h) {
        Fx.Opt o = opt(i);
        double t = (System.nanoTime() / 1.0e9) % 3600 * o.speed;
        float cx = x + w / 2, cy = y + h / 2;
        Ui.fill(g, x, y, w, h, 8, 0xC0100820);
        for (int k = 0; k < 14; k++) {
            double r = (k * .618) % 1, q = (k * .371) % 1;
            float px = x + 12 + (float) r * (w - 24), py = y + 12 + (float) q * (h - 24);
            switch (i) {
                case 0 -> { if (k < 5) { double age = (t * (.35 + q * .3) + r) % 1; float rad = (float) age * 26;
                    Ui.outline(g, px - rad, py - rad * .4f, rad * 2, rad * .8f, rad * .4f, alpha(o.color, (float) (1 - age))); } }
                case 1 -> Ui.particle(g, px + (float) Math.sin(t * (.4 + q) + k) * 7, py + (float) Math.cos(t * (.3 + r) + k * 2) * 7,
                    5 + (float) q * 7, 17, alpha(o.color, .95f));
                case 2 -> { if (k < 1) { Ui.outline(g, cx - 32, cy - 32, 64, 64, 3, alpha(o.color, .8f));
                    for (int j = 0; j < 24; j++) { double u = (t * .25 + j * .007) % 1 * 4; int side = (int) u; float f = (float) (u - side) * 64 - 32;
                        Ui.particle(g, cx + (side == 0 ? f : side == 1 ? 32 : side == 2 ? -f : -32),
                            cy + (side == 0 ? -32 : side == 1 ? f : side == 2 ? 32 : -f), 2 + j * .2f, 0, alpha(o.color, j / 24f)); } } }
                case 3 -> { for (int j = 0; j < 5; j++) { double a = (t - j * .09) * (k % 2 == 0 ? 1.4 : -.9) + k;
                    Ui.particle(g, cx + (float) Math.cos(a) * (14 + (float) r * 34), cy - h / 2 + 10 + (float) q * (h - 20) + (float) Math.sin(a) * 8,
                        3.5f - j * .5f, 0, alpha(o.color, 1 - j * .2f)); } }
                case 4 -> { if (k < 5) Ui.fill(g, x + 4, y + h - 14 - k * 14 + (float) Math.sin(t * .25 + k) * 2, w - 8, 12, 6, alpha(o.color, .4f - k * .06f)); }
                default -> { double age = (t * (.3 + r * .4) + q) % 1;
                    Ui.particle(g, px + (float) Math.sin(age * 9 + k) * 6 + (k % 4 == 0 && age > .5 ? 12 : 0), py - (float) age * 16,
                        2.5f + (float) r * 3, k % 3 == 0 ? 1 : 0, alpha(o.color, (float) Math.sin(age * Math.PI))); }
            }
        }
    }

    private void effects(GuiGraphics g) {
        panel(g, 153, 15, 470, 442);
        title(g, "Effects", 169, 28, 1.5f, 0xFFFFFFFF);
        for (int i = 0; i < 6; i++) {
            final int k = i;
            float x = 163 + (i % 3) * 152, y = 58 + (i / 3) * 196;
            frame(g, "fx" + i, x, y, 146, 188, effect == i);
            fxPreview(g, i, x + 6, y + 6, 134, 140);
            Ui.centered(g, FX_NAMES[i], x + 73, y + 154, 0xFFFFFFFF);
            Ui.centered(g, opt(i).on ? "ON" : "OFF", x + 73, y + 170, opt(i).on ? 0xFF7CFF9B : LAVENDER);
            hits.add(new Hit(x, y, 146, 188, () -> { effect = k; Sounds.ui(Sounds.SELECT); }));
        }
        Fx.Opt o = opt(effect);
        panel(g, 631, 15, 182, 442);
        Ui.text(g, FX_NAMES[effect], 643, 30, 0xFFFFFFFF);
        Ui.text(g, "Enabled", 643, 50, LAVENDER);
        toggle(g, 777, 47, o.on, () -> o.on = !o.on);
        float y = 68;
        switch (effect) {
            case 0 -> {
                y = fx(g, y, "Puddle range", o.range, 3, 16, v -> o.range = v);
                y = fx(g, y, "Puddle size", o.size, 1.5f, 8, v -> o.size = v);
                y = fx(g, y, "Coverage", o.density, 0, 1, v -> o.density = v);
                y = fx(g, y, "Reflection intensity", o.intensity, 0, 1, v -> o.intensity = v);
                y = fx(g, y, "Ripple speed", o.speed, 0, 3, v -> o.speed = v);
                y = fx(g, y, "Ripple strength", o.strength, 0, 1, v -> o.strength = v);
                y = fx(g, y, "Surface smoothness", o.smooth, 0, 1, v -> o.smooth = v);
                y = fx(g, y, "Animation variation", o.variation, 0, 1, v -> o.variation = v);
                button(g, 643, y, 158, 20, "Quality: " + new String[] {"Low", "Medium", "High"}[o.quality], false, () -> o.quality = (o.quality + 1) % 3);
                y += 26;
            }
            case 2 -> {
                y = fx(g, y, "Range", o.range, 3, 12, v -> o.range = v);
                y = fx(g, y, "Line width", o.size, .5f, 2.5f, v -> o.size = v);
                y = fx(g, y, "Glow intensity", o.intensity, 0, 1, v -> o.intensity = v);
                y = fx(g, y, "Animation speed", o.speed, 0, 3, v -> o.speed = v);
                button(g, 643, y, 158, 22, "Pattern: " + new String[] {"Flow", "Pulse", "Sparks"}[o.mode], false, () -> o.mode = (o.mode + 1) % 3);
                button(g, 643, y + 28, 158, 22, "On: " + new String[] {"Light blocks", "Ground", "Both"}[o.target], false, () -> o.target = (o.target + 1) % 3);
                y += 58;
            }
            case 4 -> {
                y = fx(g, y, "Fog distance", o.range, 12, 96, v -> o.range = v);
                y = fx(g, y, "Lighting intensity", o.intensity, 0, 1, v -> o.intensity = v);
                y = fx(g, y, "Bloom strength", o.density, 0, 1, v -> o.density = v);
                y = fx(g, y, "Bloom size", o.size, .5f, 2, v -> o.size = v);
            }
            default -> {
                y = fx(g, y, "Density", o.density, 0, 1, v -> o.density = v);
                y = fx(g, y, "Size", o.size, .4f, 2.5f, v -> o.size = v);
                y = fx(g, y, "Speed", o.speed, 0, 3, v -> o.speed = v);
                y = fx(g, y, "Intensity", o.intensity, 0, 1, v -> o.intensity = v);
                y = fx(g, y, effect == 3 ? "Swirl width" : "Range", o.range, effect == 3 ? 1 : 5, effect == 3 ? 4 : 20, v -> o.range = v);
            }
        }
        Ui.text(g, "Color", 643, y + 2, LAVENDER);
        for (int i = 0; i < FX_COLORS.length; i++) {
            final int color = FX_COLORS[i];
            float x = 643 + (i % 4) * 40, sy = y + 16 + (i / 4) * 20;
            Ui.fill(g, x, sy, 34, 15, 6, 0xFF000000 | color);
            if (o.color == color) Ui.outline(g, x - 2, sy - 2, 38, 19, 8, 0xFFFFFFFF);
            hits.add(new Hit(x, sy, 34, 15, () -> o.color = color));
        }
    }

    private float fx(GuiGraphics g, float y, String label, float value, float min, float max, Consumer<Float> set) {
        return slider(g, 643, y, 158, label, value, min, max, set);
    }


    /** The official icon if it is bundled as textures/gui/tiktok.png, otherwise a music note. */
    private static void openLink(String url) {
        String os = System.getProperty("os.name", "").toLowerCase();
        String[] cmd = os.contains("win") ? new String[] {"rundll32", "url.dll,FileProtocolHandler", url}
            : new String[] {os.contains("mac") ? "open" : "xdg-open", url};
        try { new ProcessBuilder(cmd).start(); }
        catch (java.io.IOException e) { System.err.println("[mqsqnskies] could not open " + url + ": " + e); }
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
        float r = Math.min(8, h / 2);
        if (on) UiTheme.box(g, x, y, w, h, r, alpha(Themes.mix(accent(), 0x000000, .3f), .85f), accent(), 1);
        else {
            Ui.fill(g, x, y, w, h, r, alpha(Themes.mix(0x230C48, accent(), t * .35f), .65f + .2f * t));
            Ui.outline(g, x, y, w, h, r, alpha(accent(), .35f + .65f * t));
        }
    }

    private void button(GuiGraphics g, float x, float y, float w, float h, String label, boolean on, Runnable run) {
        frame(g, tab + ":" + label + x + "," + y, x, y, w, h, on);
        Ui.centered(g, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, run));
    }

    private float slider(GuiGraphics g, float x, float y, float w, String label, float value, float min, float max, Consumer<Float> set) {
        String shown = max <= 1.6f ? Math.round(value * 100) + "%" : String.format("%.1fx", value);
        return slider(g, x, y, w, label, shown, value, min, max, set);
    }

    private float slider(GuiGraphics g, float x, float y, float w, String label, String shown, float value, float min, float max, Consumer<Float> set) {
        Ui.text(g, label, x, y, LAVENDER);
        Ui.text(g, shown, x + w - Ui.width(shown), y, 0xFFFFFFFF);
        String key = tab + label + x + y;
        float fill = (ease("s" + key, value) - min) / (max - min) * w, ty = y + 13;
        fill = Math.max(0, Math.min(w, fill));
        Ui.fill(g, x, ty, w, 3, 2, UiTheme.TRACK);
        if (fill > 1) Ui.fill(g, x, ty, fill, 3, 2, accent());
        Ui.glow(g, x + fill - 4, ty - 2.5f, 8, 8, 4, accent());
        Ui.fill(g, x + fill - 4, ty - 2.5f, 8, 8, 4, 0xFFFFFFFF);
        sliders.add(new Slider(key, x, ty - 5, w, min, max, set));
        return y + 24;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long nanos = System.nanoTime();
        float dt = Math.min(.1f, (nanos - lastFrame) / 1.0e9f);
        lastFrame = nanos;
        step = 1 - (float) Math.exp(-dt * 16);
        frameDt = dt;
        float closing = closingAt == 0 ? 0 : (System.currentTimeMillis() - closingAt) / 110f;
        if (closing >= 1) { minecraft.setScreen(null); return; }
        open = Math.min(1, open + dt * 4.5f);
        float opened = 1 - (float) Math.pow(1 - open, 3), shown = opened * (1 - closing);
        slide = Math.min(1, slide + dt * 4.5f);
        fade = Math.min(1, fade + dt * 2.5f);
        hits.clear(); sliders.clear(); hoverNow = "";

        // every page is the same size, so nothing jumps when switching
        float wanted = Math.max(.5f, Math.min(1.3f, Config.get.menuScale));
        if (dragging == null) scale = Math.min(width / VW, height / VH) * Math.min(1, wanted);
        // closing keeps its size and only fades with a small drop, so text never re-renders on the way out
        float zoom = scale * (.94f + .06f * opened);
        Ui.moving = open < 1;
        Ui.fade = 1 - Math.max(0, closing);
        ox = (width - VW * zoom) / 2; oy = (height - VH * zoom) / 2 + (1 - opened) * 14 + closing * closing * 8;
        mx = (mouseX - ox) / zoom; my = (mouseY - oy) / zoom;
        Ui.pixelScale = zoom * (float) minecraft.getWindow().getGuiScale();
        Config c = Config.get;
        Themes.Theme th = theme();
        g.fill(0, 0, width, height, alpha(0x0A0416, .22f * shown)); // the live world stays visible
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(zoom, zoom);

        if (minimized) {
            button(g, VW / 2 - 70, 0, 140, 26, "MQSQN'S SKIES  +", true, () -> { minimized = false; slide = 0; });
            g.pose().popMatrix();
            Ui.fade = 1;
            return;
        }
        if (tab != 11 && c.backdrop && !glass()) {
            if (previous != null && fade < 1) Themes.art(g, previousId, 0, 4, VW, VH - 8, c.menuOpacity * .6f * shown);
            Themes.art(g, current(), 0, 4, VW, VH - 8, c.menuOpacity * .6f * shown * (previous == null ? 1 : fade));
        }
        sidebar(g);
        // other pages are laid out on 666x442 and fitted into the space beside the sidebar
        boolean home = tab == 11;
        float k = home ? 1 : .84f, px = home ? 0 : 217.5f - 153 * k, py = home ? 0 : 70.5f - 15 * k;
        float canvasX = mx, canvasY = my, baseX = ox, baseY = oy, basePixel = Ui.pixelScale;
        int firstHit = hits.size(), firstSlider = sliders.size();
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().scale(k, k);
        mx = (mx - px) / k; my = (my - py) / k;
        ox += px * zoom; oy += py * zoom; Ui.pixelScale *= k;
        if (!home) subTabs(g);

        g.pose().pushMatrix();
        g.pose().translate(home ? 0 : (float) Math.pow(1 - slide, 3) * 46, 0);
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
        } else if (tab == 11) home(g);
        else if (tab == 13) effects(g);
        else if (tab == 2) themes(g);
        else {
            panel(g, 153, 15, 666, 442);
            if (tab == 3) sounds(g);
            else if (tab == 4) payments(g);
            else if (tab == 5) settings(g);
            else if (tab == 6) lyrics(g);
            else if (tab == 7) nowPlaying(g);
            else if (tab == 9) overlays(g);
            else if (tab == 10) emotes(g);
            else if (tab == 14) presets(g);
            else if (tab == 15) performance(g);
            else if (tab == 16) quick(g);
            else if (tab == 17) profile(g);
            else about(g);
        }
        // fades new sections in
        if (!home && slide < 1) Ui.fill(g, 153, 15, 666, 442, 12, alpha(UiTheme.PANEL, (1 - slide) * .6f));
        g.pose().popMatrix();

        if (trying >= 0) {
            button(g, VW / 2 + 60, -11, 150, 22, "Apply " + th.name(), true, () -> { int id = trying; trying = -1; apply(id); });
            button(g, VW / 2 + 220, -11, 100, 22, "Stop preview", false, this::stopTrying);
        }
        g.pose().popMatrix();
        mx = canvasX; my = canvasY; ox = baseX; oy = baseY; Ui.pixelScale = basePixel;
        // move the page's click areas to where they were actually drawn
        for (int i = firstHit; i < hits.size(); i++) {
            Hit h = hits.get(i);
            hits.set(i, new Hit(px + h.x() * k, py + h.y() * k, h.w() * k, h.h() * k, h.run()));
        }
        for (int i = firstSlider; i < sliders.size(); i++) {
            Slider q = sliders.get(i);
            sliders.set(i, new Slider(q.key(), px + q.x() * k, py + q.y() * k, q.w() * k, q.min(), q.max(), q.set()));
        }
        windowButtons(g);
        float since = (System.currentTimeMillis() - clickedAt) / 280f;
        if (since < 1) {
            float r = 4 + since * 22;
            Ui.outline(g, clickX - r, clickY - r, r * 2, r * 2, r, alpha(0xFFFFFF, .8f * (1 - since)));
        }
        if (tab != 11 && !glass()) {
            Themes.corners(g, th, VW, VH, shown);
            Themes.particles(g, th, VW, VH);
        }
        g.pose().popMatrix();
        Ui.moving = false;
        Ui.fade = 1;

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
        float y = slider(g, 172, 172, 300, "Menu Scale", Math.min(1, c.menuScale), .5f, 1, v -> c.menuScale = Math.round(v * 10) / 10f);
        slider(g, 172, y + 4, 300, "Menu Background Opacity", c.menuOpacity, 0, 1, v -> c.menuOpacity = v);
        float z = slider(g, 500, 172, 300, "Logo glow", Math.round(c.logoGlow * 100) + "%", c.logoGlow, 0, 1, v -> c.logoGlow = v);
        button(g, 500, z + 4, 300, 26, "Logo glow animation: " + (c.logoPulse ? "ON" : "OFF"), c.logoPulse, () -> c.logoPulse = !c.logoPulse);
        button(g, 500, 240, 300, 28, "MQSQN purple style: " + (c.glass ? "ON" : "OFF"), c.glass, () -> c.glass = !c.glass);
        button(g, 172, 240, 220, 28, "Reset all settings", false, () -> { Config.get = new Config(); selectedSky = Config.get.sky; selectedTheme = current(); anim.clear(); });
    }

    private void about(GuiGraphics g) {
        logo(g, 386, 40, 200, 100);
        String[] about = {"Procedural skies and particles for Minecraft.", "Version 1.2.0", "Minecraft 1.21.11, Fabric", "Made by MQSQN", "Font: Poppins (SIL Open Font License)"};
        for (int i = 0; i < about.length; i++) Ui.centered(g, about[i], 486, 140 + i * 18, LAVENDER);
    }

    private static final String[] LYRIC_PAGES = {"Main", "Modes", "Fixed", "Sync", "Motion", "Layout", "Look", "Presets"};
    private int lyricPage;

    private void flag(GuiGraphics g, float x, float y, String label, boolean on, Runnable run) {
        button(g, x, y, 300, 26, label + ": " + (on ? "ON" : "OFF"), on, run);
    }
    private float amount(GuiGraphics g, float x, float y, String label, float v, float min, float max, String unit, Consumer<Float> set) {
        String shown = unit.equals("%") ? Math.round(v * 100) + "%" : String.format("%.1f%s", v, unit);
        return slider(g, x, y, 300, label, shown, v, min, max, set) + 6;
    }

    private void lyrics(GuiGraphics g) {
        Lyrics.Settings s = Config.get.lyrics;
        Lyrics.Look l = s.look;
        Ui.text(g, "Spotify Lyrics", 172, 30, 0xFFFFFFFF);
        for (int i = 0; i < LYRIC_PAGES.length; i++) {
            final int k = i;
            button(g, 172 + i * 81, 48, 77, 24, LYRIC_PAGES[i], lyricPage == i, () -> lyricPage = k);
        }
        float a = 172, b = 500, y = 90, z = 90;
        switch (lyricPage) {
            case 0 -> {
                flag(g, a, 90, "Sky lyrics", s.enabled, () -> s.enabled = !s.enabled);
                flag(g, a, 124, "Censor Profanity", s.censor, () -> s.censor = !s.censor);
                flag(g, a, 158, "Always exactly ***", s.threeStars, () -> s.threeStars = !s.threeStars);
                flag(g, a, 192, "Preview with sample words", s.sample, () -> s.sample = !s.sample);
                Media.Track t = Media.track;
                wrap(g, !s.enabled ? "Turn on, then play music in the Spotify desktop app." : s.sample ? "Showing sample words. Close the menu to see them." : Media.status, b, 94, 300);
                if (s.enabled && !s.sample && t != null) {
                    String name = t.title() + " - " + t.artist();
                    wrap(g, s.censor ? Profanity.censor(name, s.threeStars) : name, b, 128, 300);
                    wrap(g, Lrc.get(t).status(), b, 162, 300);
                }
                wrap(g, "Lyrics come from LRCLIB (free, no account). Song title and artist are sent there to find them.", b, 210, 300);
            }
            case 1 -> {
                for (int i = 0; i < Lyrics.MODES.length; i++) {
                    final int k = i;
                    button(g, a + (i % 4) * 160, 82 + (i / 4) * 36, 154, 30, Lyrics.MODES[i], l.fixed < 0 && l.mode == i, () -> { l.mode = k; l.fixed = -1; });
                }
                flag(g, a, 376, "Random mode every line", l.randomMode, () -> l.randomMode = !l.randomMode);
                flag(g, b, 376, "Chaos Mix: calm only", l.calm, () -> l.calm = !l.calm);
                amount(g, a, 412, "Chaos Mix: animation types", l.chaosTypes, 2, 10, "", v -> l.chaosTypes = Math.round(v));
            }
            case 2 -> {
                button(g, a, 82, 154, 30, "Off (scattered)", l.fixed < 0, () -> l.fixed = -1);
                for (int i = 0; i < FixedLyrics.MODES.length; i++) {
                    final int k = i, n = i + 1;
                    button(g, a + (n % 4) * 160, 82 + (n / 4) * 34, 154, 30, FixedLyrics.MODES[i], l.fixed == i, () -> l.fixed = k);
                }
                y = amount(g, a, 224, "Horizontal position", s.fx, -90, 90, " deg", v -> s.fx = v);
                y = amount(g, a, y, "Vertical position", s.fy, 5, 75, " deg", v -> s.fy = v);
                y = amount(g, a, y, "Maximum movement", s.move, 0, 10, " deg", v -> s.move = v);
                y = amount(g, a, y, "Line spacing", s.spacing, 1.1f, 3, "x", v -> s.spacing = v);
                button(g, a, y, 300, 24, "Align: " + FixedLyrics.ALIGN[s.align], false, () -> s.align = (s.align + 1) % 3);
                z = amount(g, b, 224, "Maximum visible lines", s.lines, 1, 6, "", v -> s.lines = Math.round(v));
                z = amount(g, b, z, "Transition time", s.transition, 0, 2, "s", v -> s.transition = v);
                z = amount(g, b, z, "Previous line opacity", s.prevOpacity, 0, 1, "%", v -> s.prevOpacity = v);
                amount(g, b, z, "Upcoming line opacity", s.nextOpacity, 0, 1, "%", v -> s.nextOpacity = v);
            }
            case 3 -> {
                int ms = Math.round(s.offset * 1000);
                Ui.text(g, "Lyrics Sync Offset (+ shows lyrics earlier)", a, 86, LAVENDER);
                int[] presets = {-2000, -1000, -500, 0, 500, 1000, 2000};
                for (int i = 0; i < presets.length; i++) {
                    final int v = presets[i];
                    button(g, a + i * 92, 100, 88, 24, (v > 0 ? "+" : "") + v + " ms", ms == v, () -> s.offset = v / 1000f);
                }
                slider(g, a, 134, 640, "Fine adjustment", ms + " ms", s.offset, -5, 5, v -> s.offset = Math.round(v * 20) / 20f);
                syncInfo(g, s, a, 176);
            }
            case 4 -> {
                y = amount(g, a, y, "Movement speed", l.speed, .2f, 3, "x", v -> l.speed = v);
                y = amount(g, a, y, "Word spawn frequency", l.spawn, .5f, 3, "x", v -> l.spawn = v);
                y = amount(g, a, y, "Randomness intensity", l.randomness, 0, 1, "%", v -> l.randomness = v);
                y = amount(g, a, y, "Word rotation", l.rotation, 0, 45, " deg", v -> l.rotation = v);
                flag(g, a, y, "Randomize speeds", l.randomSpeeds, () -> l.randomSpeeds = !l.randomSpeeds);
                z = amount(g, b, z, "Fade in", l.fadeIn, 0, 2, "s", v -> l.fadeIn = v);
                z = amount(g, b, z, "Fade out", l.fadeOut, 0, 2, "s", v -> l.fadeOut = v);
                z = amount(g, b, z, "Trail length", l.trail, 0, 1, "%", v -> l.trail = v);
                z = amount(g, b, z, "Simulated depth", l.depth, 0, 1, "%", v -> l.depth = v);
                button(g, b, z, 300, 26, "Direction: " + Lyrics.DIRECTIONS[l.direction], false, () -> l.direction = (l.direction + 1) % 5);
            }
            case 5 -> {
                y = amount(g, a, y, "Scatter amount", l.scatter, 0, 1, "%", v -> l.scatter = v);
                y = amount(g, a, y, "Maximum visible words", l.maxWords, 1, 20, "", v -> l.maxWords = Math.round(v));
                y = amount(g, a, y, "Minimum distance", l.minDist, 0, 8, " deg", v -> l.minDist = v);
                y = amount(g, a, y, "Maximum distance", l.maxDist, 5, 60, " deg", v -> l.maxDist = v);
                flag(g, a, y, "New positions every line", s.newPositions, () -> s.newPositions = !s.newPositions);
                z = amount(g, b, z, "Sky area width", s.width, 30, 180, " deg", v -> s.width = v);
                z = amount(g, b, z, "Sky area bottom", s.low, 5, 60, " deg", v -> s.low = v);
                z = amount(g, b, z, "Sky area top", s.high, 15, 80, " deg", v -> s.high = v);
                z = amount(g, b, z, s.follow ? "Turn from where you look" : "Compass direction", s.yaw, -180, 180, " deg", v -> s.yaw = Math.round(v / 5) * 5);
                flag(g, b, z, "Follow where you look", s.follow, () -> s.follow = !s.follow);
            }
            case 6 -> {
                button(g, a, y, 300, 26, "Font: " + Lyrics.FONTS[l.font], false, () -> l.font = (l.font + 1) % 3);
                button(g, a, y + 34, 300, 26, "Color: " + Lyrics.COLOR_NAMES[l.color], false, () -> l.color = (l.color + 1) % Lyrics.COLORS.length);
                Ui.fill(g, a + 12, y + 40, 14, 14, 7, 0xFF000000 | Lyrics.COLORS[l.color]);
                flag(g, a, y + 68, "Randomize colors", l.randomColors, () -> l.randomColors = !l.randomColors);
                flag(g, a, y + 102, "Randomize word sizes", l.randomSizes, () -> l.randomSizes = !l.randomSizes);
                z = amount(g, b, z, "Minimum word size", l.minSize, 1, 6, " deg", v -> l.minSize = v);
                z = amount(g, b, z, "Maximum word size", l.maxSize, 1, 8, " deg", v -> l.maxSize = v);
                z = amount(g, b, z, "Opacity", l.opacity, 0, 1, "%", v -> l.opacity = v);
                amount(g, b, z, "Glow intensity", l.glow, 0, 1, "%", v -> l.glow = v);
            }
            default -> {
                List<String> names = new ArrayList<>(Lyrics.BUILT_IN.keySet());
                for (String n : s.saved.keySet()) if (!names.contains(n)) names.add(n);
                for (int i = 0; i < Math.min(names.size(), 24); i++) {
                    String n = names.get(i);
                    button(g, a + (i % 4) * 160, 90 + (i / 4) * 36, 154, 30, s.saved.containsKey(n) ? n + " *" : n, n.equals(s.preset), () -> Lyrics.load(s, n));
                }
                button(g, a, 340, 300, 28, "Save current as new preset", false, () -> {
                    int i = 1;
                    while (s.saved.containsKey("My Preset " + i)) i++;
                    if (names.size() >= 24) return;
                    s.preset = "My Preset " + i;
                    s.saved.put(s.preset, Lyrics.copy(l));
                });
                button(g, b, 340, 300, 28, "Save changes to " + s.preset, false, () -> s.saved.put(s.preset, Lyrics.copy(l)));
                button(g, a, 374, 300, 28, (Lyrics.BUILT_IN.containsKey(s.preset) ? "Reset " : "Delete ") + s.preset, false, () -> {
                    s.saved.remove(s.preset);
                    if (!Lyrics.BUILT_IN.containsKey(s.preset)) s.preset = "Dreamy";
                    Lyrics.load(s, s.preset);
                });
                wrap(g, "Click a preset to use it. Edit anything on the other pages, then save. * means you saved your own version.", a, 414, 620);
            }
        }
    }

    private void syncInfo(GuiGraphics g, Lyrics.Settings s, float x, float y) {
        Media.Track t = Media.track;
        Lrc.Song song = t == null || !s.enabled ? null : Lrc.get(t);
        String position = "-", stamp = "-", line = "-", next = "-", source = song == null ? "-" : song.status();
        if (song != null) {
            double pos = t.now();
            var lines = song.lines();
            int i = -1;
            while (i + 1 < lines.size() && lines.get(i + 1).time() <= pos + s.offset) i++;
            position = String.format("%.2f s", pos);
            if (i >= 0) {
                stamp = String.format("%.2f s", lines.get(i).time());
                line = s.censor ? Profanity.censor(lines.get(i).text(), s.threeStars) : lines.get(i).text();
                source = "LRCLIB, " + (lines.get(i).words() != null ? "word timing" : "line timing only");
            }
            if (i + 1 < lines.size()) next = String.format("%.2f s", lines.get(i + 1).time());
        }
        String[][] rows = {{"Spotify position", position}, {"Current lyric time", stamp},
            {"Offset", Math.round(s.offset * 1000) + " ms"}, {"Current lyric", line}, {"Next lyric time", next},
            {"Timing source", source}, {"Windows timeline", Media.clockInfo}};
        for (String[] row : rows) {
            Ui.text(g, row[0], x, y, LAVENDER);
            String v = row[1];
            while (v.length() > 1 && Ui.width(v) > 500) v = v.substring(0, v.length() - 1);
            Ui.text(g, v, x + 140, y, 0xFFFFFFFF);
            y += 16;
        }
    }

    private static final String[] OVERLAY_PAGES = {"Style", "Target", "Color & Glow", "Puddle Shine"};
    private int overlayPage;

    private void overlays(GuiGraphics g) {
        BlockOverlay.Settings o = Config.get.overlay;
        Ui.text(g, "Block Overlay", 172, 30, 0xFFFFFFFF);
        for (int i = 0; i < OVERLAY_PAGES.length; i++) {
            final int k = i;
            button(g, 172 + i * 116, 48, 110, 24, OVERLAY_PAGES[i], overlayPage == i, () -> overlayPage = k);
        }
        float a = 172, b = 500, y = 90, z = 90;
        switch (overlayPage) {
            case 0 -> {
                flag(g, a, 90, "Targeted block overlay", o.enabled, () -> o.enabled = !o.enabled);
                for (int i = 0; i < BlockOverlay.STYLES.length; i++) {
                    final int k = i;
                    button(g, a + (i % 4) * 160, 130 + (i / 4) * 40, 154, 32, BlockOverlay.STYLES[i], o.style == i, () -> BlockOverlay.style(o, k));
                }
                wrap(g, "Outlines only the block your crosshair is on, while it is within reach.", a, 264, 620);
                button(g, a, 300, 300, 30, "Apply Violet Energy look", false, () -> {
                    BlockOverlay.style(o, 1);
                    o.enabled = true; o.colorMode = 4; o.color = 0xA855F7; o.thickness = 1.4f; o.glow = .9f; o.glowRadius = .07f; o.opacity = 1;
                    BlockOverlay.Puddle w = Config.get.puddle;
                    w.enabled = true; w.topOnly = false; w.color = 0x9B5CFF; w.shine = 1.1f; w.opacity = .85f; w.speed = 1; w.movement = 1; w.distortion = .5f;
                });
            }
            case 1 -> {
                flag(g, a, 90, "Show block name", o.showName, () -> o.showName = !o.showName);
                flag(g, a, 122, "Show distance", o.showDistance, () -> o.showDistance = !o.showDistance);
                flag(g, a, 154, "Only while holding an item", o.onlyHolding, () -> o.onlyHolding = !o.onlyHolding);
                button(g, a, 190, 300, 26, "Use the item in my hand", false, () -> o.item = BlockOverlay.heldItem());
                Ui.text(g, "Item: " + (o.item.isEmpty() ? "none chosen" : o.item.replace('_', ' ')), a, 224, LAVENDER);
                z = amount(g, b, z, "Longest outline distance", o.maxDistance, 1, 6, " blocks", v -> o.maxDistance = v);
                wrap(g, "This can only shorten the outline range. It never changes how far you can reach.", b, z + 4, 300);
                amount(g, b, z + 50, "Switch fade", o.fade, 0, .4f, "s", v -> o.fade = v);
            }
            case 3 -> {
                BlockOverlay.Puddle w = Config.get.puddle;
                flag(g, a, 90, "Puddle Shine", w.enabled, () -> w.enabled = !w.enabled);
                flag(g, a, 122, "Top face only", w.topOnly, () -> w.topOnly = !w.topOnly);
                flag(g, a, 154, "Jump ripples", w.ripple, () -> w.ripple = !w.ripple);
                y = rgb(g, a, 190, "Reflection", w.color, v -> w.color = v);
                Ui.fill(g, a, y, 300, 14, 5, 0xFF000000 | w.color);
                z = amount(g, b, z, "Shine intensity", w.shine, 0, 2, "x", v -> w.shine = v);
                z = amount(g, b, z, "Opacity", w.opacity, 0, 1, "%", v -> w.opacity = v);
                z = amount(g, b, z, "Animation speed", w.speed, 0, 3, "x", v -> w.speed = v);
                z = amount(g, b, z, "Reflection movement", w.movement, 0, 2, "x", v -> w.movement = v);
                z = amount(g, b, z, "Surface ripple", w.distortion, 0, 1, "%", v -> w.distortion = v);
                wrap(g, "Held-item and range rules apply to the block you look at.", b, z + 6, 300);
            }
            default -> {
                button(g, a, y, 300, 26, "Color mode: " + BlockOverlay.COLOR_MODES[o.colorMode], false, () -> o.colorMode = (o.colorMode + 1) % BlockOverlay.COLOR_MODES.length);
                y = rgb(g, a, y + 34, "Outline", o.color, v -> o.color = v);
                y = rgb(g, a, y, "Secondary", o.color2, v -> o.color2 = v);
                Ui.fill(g, a, y, 145, 14, 5, 0xFF000000 | o.color);
                Ui.fill(g, a + 155, y, 145, 14, 5, 0xFF000000 | o.color2);
                z = amount(g, b, z, "Outline thickness", o.thickness, .5f, 4, "x", v -> o.thickness = v);
                z = amount(g, b, z, "Glow intensity", o.glow, 0, 1, "%", v -> o.glow = v);
                z = amount(g, b, z, "Glow radius (of a block)", o.glowRadius, 0, .25f, "%", v -> o.glowRadius = v);
                z = amount(g, b, z, "Opacity", o.opacity, 0, 1, "%", v -> o.opacity = v);
                z = amount(g, b, z, "Animation speed", o.animSpeed, 0, 3, "x", v -> o.animSpeed = v);
                z = amount(g, b, z, "Pulse intensity", o.pulse, 0, 1, "%", v -> o.pulse = v);
                amount(g, b, z, "Rainbow speed", o.rainbowSpeed, 0, 3, "x", v -> o.rainbowSpeed = v);
            }
        }
    }

    private static final String[] DANCE_CATS = {"All", "Trending", "Classic", "K-pop style", "Hip-hop", "Meme", "Favorites", "Recent"};
    private String chosenDance = "Twin Nem";
    private PlayerModel wideModel, slimModel;

    private void emotes(GuiGraphics g) {
        Emotes.Settings s = Config.get.dances;
        Ui.text(g, "Emotes: Dances", 172, 26, 0xFFFFFFFF);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Ui.outline(g, 300, 20, 200, 22, 7, alpha(accent(), .7f));
        Ui.text(g, query.isEmpty() ? "Type to search" : query + (caret ? "|" : ""), 310, 27, query.isEmpty() ? 0xFFA08CC0 : 0xFFFFFFFF);
        for (int i = 0; i < DANCE_CATS.length; i++) {
            final int k = i;
            button(g, 172 + i * 80, 50, 76, 22, DANCE_CATS[i], category == i, () -> { category = k; scroll = 0; });
        }
        List<String> names = new ArrayList<>();
        if (category == 7) { for (String n : s.recent) if (Emotes.find(n) != null && matches(n)) names.add(n); }
        else for (Dances.Dance d : Dances.ALL)
            if (matches(d.name()) && (category == 0 || category == 6 && s.favorites.contains(d.name()) || d.category().equals(DANCE_CATS[category])))
                names.add(d.name());
        int rows = 12;
        maxScroll = Math.max(0, names.size() - rows);
        scroll = Math.min(scroll, maxScroll);
        String previewName = chosenDance;
        for (int i = 0; i < rows && i + scroll < names.size(); i++) {
            String n = names.get(i + scroll);
            float y = 82 + i * 29;
            if (mx >= 172 && mx < 470 && my >= y && my < y + 25) previewName = n;
            button(g, 172, y, 298, 25, (s.favorites.contains(n) ? "* " : "") + n, n.equals(chosenDance), () -> chosenDance = n);
        }
        if (names.isEmpty()) Ui.text(g, "Nothing here yet", 180, 90, LAVENDER);
        preview(g, Emotes.find(previewName), 490, 80, 310, 172);
        Ui.centered(g, previewName, 645, 236, 0xFFFFFFFF);

        button(g, 490, 258, 100, 24, "Dance", false, () -> { Emotes.play(chosenDance); onClose(); });
        button(g, 595, 258, 100, 24, s.favorites.contains(chosenDance) ? "Unfavorite" : "Favorite", false,
            () -> { if (!s.favorites.remove(chosenDance)) s.favorites.add(chosenDance); });
        button(g, 700, 258, 100, 24, "Stop", Emotes.playing() != null, Emotes::stop);
        slider(g, 490, 290, 310, "Dance speed", String.format("%.1fx", s.speed), s.speed, .5f, 2, v -> s.speed = Math.round(v * 10) / 10f);
        button(g, 490, 316, 152, 22, "Loop: " + onOff(s.loop), s.loop, () -> s.loop = !s.loop);
        button(g, 648, 316, 152, 22, "Sounds: " + onOff(s.sounds), s.sounds, () -> s.sounds = !s.sounds);
        button(g, 490, 342, 152, 22, "Particles: " + onOff(s.particles), s.particles, () -> s.particles = !s.particles);
        button(g, 648, 342, 152, 22, "Auto camera: " + onOff(s.autoCamera), s.autoCamera, () -> s.autoCamera = !s.autoCamera);
        Ui.text(g, "Put the chosen dance in a key / wheel slot:", 490, 372, LAVENDER);
        for (int i = 0; i < 8; i++) {
            final int k = i;
            boolean on = chosenDance.equals(s.slots[i]);
            button(g, 490 + i % 4 * 78, 386 + i / 4 * 26, 74, 22, (i + 1) + ": " + Emotes.slotKey(i), on, () -> s.slots[k] = on ? null : chosenDance);
        }
        wrap(g, "Set keys in Controls. Only you see your dances; other players do not.", 172, 436, 640);
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    /** Your own skin doing the dance, drawn as a real 3D model. */
    private void preview(GuiGraphics g, Dances.Dance d, float x, float y, float w, float h) {
        Ui.fill(g, x, y, w, h, 10, alpha(accent(), .12f));
        if (d == null || minecraft.player == null) { Ui.centered(g, "Join a world to preview", x + w / 2, y + h / 2, 0xFFFFFFFF); return; }
        if (wideModel == null) {
            wideModel = new PlayerModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slimModel = new PlayerModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        var skin = minecraft.player.getSkin();
        PlayerModel model = skin.model() == PlayerModelType.SLIM ? slimModel : wideModel;
        float beat = (float) ((System.nanoTime() / 1.0e9) % 3600) * d.bpm() / 60 * Config.get.dances.speed;
        model.resetPose();
        Emotes.blend(model, Dances.sample(d, beat, true), 1);
        // this call ignores the 2D transform, so convert the box to screen units
        float zoom = Ui.pixelScale / (float) minecraft.getWindow().getGuiScale();
        int x0 = Math.round(ox + x * zoom), y0 = Math.round(oy + y * zoom);
        int x1 = Math.round(ox + (x + w) * zoom), y1 = Math.round(oy + (y + h - 16) * zoom);
        g.submitSkinRenderState(model, skin.body().texturePath(), (y1 - y0) / 2.6f, -5, 15, -1.0625f, x0, y0, x1, y1);
    }

    private float rgb(GuiGraphics g, float x, float y, String label, int color, Consumer<Integer> set) {
        String[] names = {" red", " green", " blue"};
        for (int i = 0; i < 3; i++) {
            final int shift = 16 - i * 8;
            int value = color >> shift & 255;
            y = slider(g, x, y, 300, label + names[i], "" + value, value, 0, 255,
                v -> set.accept(color & ~(255 << shift) | Math.round(v) << shift)) + 2;
        }
        return y;
    }

    private static final String[] CARD_PAGES = {"Card", "Style", "Text", "Parts", "Motion", "Art Glow", "Diagnostics"};
    private int cardPage;

    private void nowPlaying(GuiGraphics g) {
        NowPlaying.Card c = Config.get.card;
        Ui.text(g, "Now Playing", 172, 30, 0xFFFFFFFF);
        for (int i = 0; i < CARD_PAGES.length; i++) {
            final int k = i;
            button(g, 172 + i * 91, 48, 87, 24, CARD_PAGES[i], cardPage == i, () -> cardPage = k);
        }
        float x = 172, y = 86;
        switch (cardPage) {
            case 0 -> {
                flag(g, 500, 360, "Automatic Album Theme", c.albumTheme, () -> c.albumTheme = !c.albumTheme);
                flag(g, x, y, "Music card", c.enabled, () -> c.enabled = !c.enabled);
                button(g, x, y + 32, 300, 26, "Position: " + NowPlaying.ANCHORS[c.anchor], false, () -> c.anchor = (c.anchor + 1) % NowPlaying.ANCHORS.length);
                button(g, x, y + 64, 148, 24, "Drag on screen", false, () -> minecraft.setScreen(new CardPlaceScreen(this)));
                button(g, x + 152, y + 64, 148, 24, "Reset position", false, () -> { c.anchor = 0; c.x = .5f; c.y = .1f; });
                y = amount(g, x, y + 94, "Custom X", c.x, 0, 1, "%", v -> { c.x = v; c.anchor = 8; });
                y = amount(g, x, y, "Custom Y", c.y, 0, 1, "%", v -> { c.y = v; c.anchor = 8; });
                y = amount(g, x, y, "Width", c.width, 140, 360, " px", v -> c.width = Math.round(v));
                y = amount(g, x, y, "Height", c.height, 32, 180, " px", v -> c.height = Math.round(v));
                y = amount(g, x, y, "Card scale", c.scale, NowPlaying.MIN_SCALE, NowPlaying.MAX_SCALE, "%", v -> c.scale = Math.round(v * 20) / 20f);
                y = amount(g, x, y, "Album artwork size", c.artSize, 20, 160, " px", v -> c.artSize = Math.round(v));
                button(g, x, y, 300, 24, "Reset scale (now " + Math.round(c.scale * 100) + "%)", false, () -> c.scale = 1);
            }
            case 1 -> {
                for (int i = 0; i < NowPlaying.STYLES.length; i++) {
                    final int k = i;
                    button(g, x + (i % 3) * 101, y + (i / 3) * 28, 96, 24, NowPlaying.STYLES[i], c.style == i, () -> NowPlaying.style(c, k));
                }
                y = amount(g, x, y + 62, "Background opacity", c.opacity, 0, 1, "%", v -> c.opacity = v);
                y = amount(g, x, y, "Frosted glass", c.frost, 0, 1, "%", v -> c.frost = v);
                y = amount(g, x, y, "Corner radius", c.radius, 0, 30, " px", v -> c.radius = v);
                y = amount(g, x, y, "Border thickness", c.border, 0, 4, " px", v -> c.border = v);
                y = amount(g, x, y, "Glow intensity", c.glow, 0, 1, "%", v -> c.glow = v);
                button(g, x, y, 300, 26, "Border color: " + (c.albumTheme ? "Album (automatic)" : Lyrics.COLOR_NAMES[c.borderColor]), false, () -> c.borderColor = (c.borderColor + 1) % Lyrics.COLORS.length);
            }
            case 2 -> {
                button(g, x, y, 300, 26, "Font: " + NowPlaying.FONTS[c.font], false, () -> c.font = (c.font + 1) % 2);
                y = amount(g, x, y + 36, "Song title size", c.titleSize, .7f, 2, "x", v -> c.titleSize = v);
                y = amount(g, x, y, "Artist text size", c.artistSize, .6f, 1.8f, "x", v -> c.artistSize = v);
                y = amount(g, x, y, "Progress bar thickness", c.bar, 1, 8, " px", v -> c.bar = v);
                button(g, x, y, 300, 26, "Progress color: " + (c.albumTheme ? "Album (automatic)" : Lyrics.COLOR_NAMES[c.barColor]), false, () -> c.barColor = (c.barColor + 1) % Lyrics.COLORS.length);
            }
            case 3 -> {
                String[] names = {"Album artwork", "Song title", "Artist", "Album name", "Spotify icon", "Playback progress", "Playback controls", "Remaining time", "Crop artwork frame"};
                boolean[] on = {c.art, c.title, c.artist, c.album, c.icon, c.progress, c.controls, c.remaining, c.cropArt};
                Runnable[] run = {() -> c.art = !c.art, () -> c.title = !c.title, () -> c.artist = !c.artist, () -> c.album = !c.album,
                    () -> c.icon = !c.icon, () -> c.progress = !c.progress, () -> c.controls = !c.controls, () -> c.remaining = !c.remaining, () -> c.cropArt = !c.cropArt};
                for (int i = 0; i < names.length; i++) flag(g, x, y + i * 31, names[i], on[i], run[i]);
            }
            case 4 -> {
                for (int i = 0; i < NowPlaying.ANIMS.length; i++) {
                    final int k = i;
                    button(g, x + (i % 2) * 153, y + (i / 2) * 30, 147, 26, NowPlaying.ANIMS[i], c.anim == i, () -> c.anim = k);
                }
                y = amount(g, x, y + 160, "Duration", c.duration, .1f, 2, "s", v -> c.duration = v);
                y = amount(g, x, y, "Speed", c.speed, .25f, 3, "x", v -> c.speed = v);
                amount(g, x, y, "Intensity", c.intensity, 0, 2, "x", v -> c.intensity = v);
                flag(g, x, 340, "Floating motion", c.floating, () -> c.floating = !c.floating);
                float fa = amount(g, x, 372, "Float intensity", c.floatIntensity, 0, 2, "x", v -> c.floatIntensity = v);
                amount(g, x, fa, "Float speed", c.floatSpeed, .2f, 3, "x", v -> c.floatSpeed = v);
                float fb = amount(g, 500, 322, "Vertical distance", c.floatY, 0, 15, " px", v -> c.floatY = v);
                fb = amount(g, 500, fb - 3, "Horizontal distance", c.floatX, 0, 10, " px", v -> c.floatX = v);
                fb = amount(g, 500, fb - 3, "Rotation", c.floatTilt, 0, 4, " deg", v -> c.floatTilt = v);
                amount(g, 500, fb - 3, "Smoothness", c.floatSmooth, 0, 1, "%", v -> c.floatSmooth = v);
            }
            case 5 -> {
                button(g, x, y, 300, 26, "Glow color: " + NowPlaying.GLOW_MODES[c.artGlowMode], false,
                    () -> c.artGlowMode = (c.artGlowMode + 1) % NowPlaying.GLOW_MODES.length);
                flag(g, x, y + 30, "Animated glow", c.artGlowAnim, () -> c.artGlowAnim = !c.artGlowAnim);
                y = amount(g, x, y + 66, "Glow intensity", c.artGlow, 0, 2, "%", v -> c.artGlow = v);
                y = amount(g, x, y, "Glow radius", c.artGlowRadius, 1, 30, " px", v -> c.artGlowRadius = v);
                y = amount(g, x, y, "Glow opacity", c.artGlowOpacity, 0, 1, "%", v -> c.artGlowOpacity = v);
                if (c.artGlowMode == 2) {
                    String[] names = {"Custom red", "Custom green", "Custom blue"};
                    for (int i = 0; i < 3; i++) {
                        final int shift = 16 - i * 8;
                        int value = c.artGlowColor >> shift & 255;
                        y = slider(g, x, y, 260, names[i], "" + value, value, 0, 255,
                            v -> c.artGlowColor = c.artGlowColor & ~(255 << shift) | Math.round(v) << shift) + 6;
                    }
                    Ui.fill(g, x + 272, y - 78, 28, 62, 6, 0xFF000000 | c.artGlowColor);
                }
            }
            default -> {
                diagnostics(g);
                return;
            }
        }
        Ui.text(g, "Live preview", 500, 90, LAVENDER);
        float[] at = NowPlaying.preview(g, 500, 106, 305, 1);
        if (at == null) {
            wrap(g, c.enabled || Config.get.lyrics.enabled ? Media.status : "Turn the music card on to connect.", 500, 110, 300);
            return;
        }
        if (c.controls) {
            float[][] b = NowPlaying.buttons();
            for (int i = 0; i < 5; i++) {
                String command = NowPlaying.button(i);
                hits.add(new Hit(at[0] + (b[i][0] - 10) * at[2], at[1] + (b[i][1] - 10) * at[2], 20 * at[2], 20 * at[2], () -> Media.command(command)));
            }
            if (cardPage != 4) wrap(g, "The buttons work here. For in-game keys, bind them under Controls.", 500, 320, 300);
        }
    }

    private static String ago(long at) { return at == 0 ? "never" : (System.currentTimeMillis() - at) / 1000 + "s ago"; }

    private void diagnostics(GuiGraphics g) {
        Media.Track t = Media.track;
        String[][] rows = {
            {"Reader status", Media.status},
            {"Spotify process", Media.processSeen ? "detected" : "not detected"},
            {"Spotify media session", Media.sessionSeen ? "detected" : "not detected"},
            {"Apps with media sessions", Media.sessions},
            {"Playback status", Media.playback},
            {"Song title", t == null ? "-" : t.title()},
            {"Artist", t == null ? "-" : t.artist()},
            {"Position", t == null ? "-" : String.format("%.1f of %.1f s", t.now(), t.duration())},
            {"Last successful detection", ago(Media.lastSeen)},
            {"Last message from reader", ago(Media.lastLine)},
            {"Lyrics provider", !Config.get.lyrics.enabled ? "lyrics are off" : t == null ? "no song yet" : Lrc.get(t).status()},
            {"Album artwork", Media.artStatus},
            {"Last error", Media.error}};
        float y = 86;
        for (String[] row : rows) {
            Ui.text(g, row[0], 172, y, LAVENDER);
            String v = row[1];
            if (Config.get.lyrics.censor) v = Profanity.censor(v, Config.get.lyrics.threeStars);
            int lines = 0;
            while (!v.isEmpty() && lines++ < 3) {
                int n = v.length();
                while (n > 1 && Ui.width(v.substring(0, n)) > 460) n--;
                Ui.text(g, v.substring(0, n), 340, y, 0xFFFFFFFF);
                v = v.substring(n);
                y += 11;
            }
            y += lines == 0 ? 22 : 11;
        }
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
        Ui.text(g, "Plays a sound when a player pays you on DonutSMP.", 172, 46, LAVENDER);
        button(g, 172, 70, 300, 30, "Payment sounds: " + (c.payments ? "ON" : "OFF"), c.payments, () -> c.payments = !c.payments);
        Ui.text(g, "Sound", 172, 120, LAVENDER);
        button(g, 172, 134, 34, 28, "<", false, () -> c.sound = Sounds.next(c.sound, -1));
        button(g, 210, 134, 224, 28, c.sound.replace('_', ' '), false, () -> Sounds.play(c.sound, c.volume, 1));
        button(g, 438, 134, 34, 28, ">", false, () -> c.sound = Sounds.next(c.sound, 1));
        Ui.text(g, "Minimum amount (click, type like 500K or 1M, press Enter)", 172, 182, LAVENDER);
        button(g, 172, 196, 300, 28, editing ? typed + "|" : Payment.format(c.soundMin), editing, () -> { editing = true; typed = ""; });
        slider(g, 172, 246, 300, "Volume", c.volume, 0, 1, v -> c.volume = v);
        button(g, 172, 290, 300, 32, "Test sound", true, () -> Sounds.play(c.sound, c.volume, 1));
    }

    private void toggle(GuiGraphics g, float x, float y, boolean on, Runnable run) {
        float k = ease("tg" + x + "," + y, on ? 1 : 0);
        Ui.glow(g, x, y, 28, 14, 7, alpha(accent(), k * .8f));
        Ui.fill(g, x, y, 28, 14, 7, 0xFF000000 | Themes.mix(0x2C1C46, accent(), k));
        Ui.fill(g, x + 2 + k * 14, y + 2, 10, 10, 5, 0xFFFFFFFF);
        hits.add(new Hit(x, y, 28, 14, run));
    }

    private void chip(GuiGraphics g, float x, float y, float w, String icon, String label, int tint, boolean on, Runnable run) {
        frame(g, "chip" + x + "," + y, x, y, w, 24, on);
        int color = on ? 0xFFFFFFFF : LAVENDER;
        float content = 10 + (label.isEmpty() ? 0 : 3 + Ui.width(label)), left = x + (w - content) / 2;
        Art.icon(g, icon, left + 5, y + 12, 10, tint == 0 ? color : tint);
        if (!label.isEmpty()) Ui.text(g, label, left + 13, y + 8, color);
        hits.add(new Hit(x, y, w, 24, run));
    }

    private void themes(GuiGraphics g) {
        Config c = Config.get;
        panel(g, 144, 34, 678, 422);
        Art.icon(g, "themes", 170, 59, 30, 0xFFE0C0FF);
        title(g, "Menu Themes", 194, 43, 1.7f, 0xFFFFFFFF);
        Ui.text(g, "Customize the look and feel of your Skies menu!", 194, 65, LAVENDER);
        toggle(g, 457, 52, c.themeParticles, () -> c.themeParticles = !c.themeParticles);
        Ui.text(g, "Enable Theme Particles", 491, 55, BRIGHT);
        Ui.fill(g, 595, 46, 1, 30, 0, alpha(accent(), .6f));
        slider(g, 607, 46, 97, "Density", c.pDensity, 0, 1.5f, v -> c.pDensity = v);
        slider(g, 722, 46, 86, "Speed", c.pSpeed, 0, 3, v -> c.pSpeed = v);

        Ui.fill(g, 151, 91, 180, 24, 8, 0x60100422);
        Ui.outline(g, 151, 91, 180, 24, 8, alpha(accent(), .65f));
        Art.icon(g, "search", 164, 103, 10, LAVENDER);
        Ui.text(g, query.isEmpty() ? "Search themes..." : query + "|", 176, 99, query.isEmpty() ? 0xFFA08CC0 : 0xFFFFFFFF);
        String[] cats = {"All", "Seasonal", "Nature", "Fantasy", "Space", ""};
        String[] catIcons = {"all", "particles", "crown", "star", "about", "staroff"};
        float[] cx = {338, 380, 444, 498, 556, 601}, cw = {39, 62, 52, 56, 43, 20};
        for (int i = 0; i < cats.length; i++) {
            final int k = i;
            chip(g, cx[i], 91, cw[i], catIcons[i], cats[i], 0, category == i, () -> { if (category != k) { category = k; page = 0; slide = 0; Sounds.ui(Sounds.TAB); } });
        }
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < Themes.ALL.length; i++)
            if (matches(Themes.ALL[i].name()) && (category == 0 || category == 5 && c.themeFavorites.contains(i) || Themes.ALL[i].cat() == category)) list.add(i);
        int pages = Math.max(1, (list.size() + 19) / 20);
        page = Math.min(page, pages - 1);
        for (int n = page * 20; n < Math.min(list.size(), page * 20 + 20); n++) {
            final int id = list.get(n);
            Themes.Theme th = Themes.ALL[id];
            float x = 152 + (n % 5) * 93.3f, y = 123 + ((n % 20) / 5) * 72;
            frame(g, "theme" + id, x, y, 88, 69, selectedTheme == id);
            float zoom = anim.getOrDefault("htheme" + id, 0f);
            Themes.art(g, id, x + 1.5f - zoom, y + 1.5f - zoom, 85 + zoom * 2, 66 + zoom * 2, 1);
            boolean two = Ui.width(th.name()) > 82;
            Ui.fill(g, x + 2, y + (two ? 47 : 52), 84, two ? 20 : 15, 5, 0xC0140628);
            if (two) {
                int cut = th.name().lastIndexOf(' ');
                Ui.centered(g, th.name().substring(0, cut), x + 44, y + 49, 0xFFFFFFFF);
                Ui.centered(g, th.name().substring(cut + 1), x + 44, y + 58, 0xFFFFFFFF);
            } else Ui.centered(g, th.name(), x + 44, y + 56, 0xFFFFFFFF);
            boolean fav = c.themeFavorites.contains(id);
            Ui.fill(g, x + 71, y + 3, 14, 14, 5, 0x90200A40);
            Art.icon(g, fav ? "star" : "staroff", x + 78, y + 10, 11, fav ? 0xFFFFD040 : 0xFFFFFFFF);
            if (current() == id) Art.icon(g, "crown", x + 10, y + 10, 11, 0xFFFFD45A);
            // star first, so it wins over the card underneath
            hits.add(new Hit(x + 68, y, 20, 20, () -> { if (!c.themeFavorites.remove(id)) c.themeFavorites.add(id); }));
            hits.add(new Hit(x, y, 88, 69, () -> { selectedTheme = id; picked = System.currentTimeMillis(); Sounds.ui(Sounds.SELECT); }));
        }
        button(g, 348, 413, 18, 18, "<", false, () -> { page = Math.floorMod(page - 1, pages); slide = .4f; });
        Ui.centered(g, (page + 1) + " / " + pages, 392, 418, 0xFFFFFFFF);
        button(g, 418, 413, 18, 18, ">", false, () -> { page = Math.floorMod(page + 1, pages); slide = .4f; });
        button(g, 151, 432, 95, 21, "Random Theme", false, () -> { selectedTheme = new Random().nextInt(Themes.ALL.length); apply(selectedTheme); });
        button(g, 257, 432, 86, 21, "Reset Theme", false, () -> {
            selectedTheme = 0; apply(0);
            c.pDensity = .7f; c.pSpeed = 1; c.pSize = 1; c.pOpacity = .85f; c.pIntensity = 1; c.pDirection = 0;
        });

        Themes.Theme th = Themes.ALL[selectedTheme];
        livePreview(g, selectedTheme, 627, 93, 188);
        hits.add(new Hit(627, 93, 188, 105, () -> { previousId = current(); previous = theme(); fade = 0; trying = selectedTheme; }));
        Ui.text(g, "Click to try it full size", 660, 82, LAVENDER);
        float since = (System.currentTimeMillis() - picked) / 350f;
        if (since < 1) Ui.fill(g, 627, 93, 188, 105, 8, alpha(0x14062A, 1 - since));
        Ui.outline(g, 627, 93, 188, 105, 8, accent());
        title(g, th.name(), 631, 206, th.name().length() > 17 ? 1.1f : 1.35f, 0xFFFFFFFF);
        wrap(g, th.about(), 631, 225, 180);
        String[] kinds = {"", "Seasonal", "Nature", "Fantasy", "Space"};
        Ui.fill(g, 631, 251, 66, 20, 8, alpha(accent(), .25f));
        Ui.centered(g, kinds[th.cat()], 664, 257, BRIGHT);
        boolean fav = c.themeFavorites.contains(selectedTheme);
        chip(g, 747, 249, 66, fav ? "star" : "staroff", "Favorite", 0, fav,
            () -> { if (!c.themeFavorites.remove(selectedTheme)) c.themeFavorites.add(selectedTheme); });
        Ui.fill(g, 627, 278, 188, 128, 10, 0x50100422);
        Ui.outline(g, 627, 278, 188, 128, 10, alpha(accent(), .5f));
        Art.icon(g, "themes", 640, 289, 11, BRIGHT);
        Ui.text(g, "Theme Settings", 650, 285, BRIGHT);
        float y = slider(g, 634, 297, 174, "Background Opacity", c.menuOpacity, 0, 1, v -> c.menuOpacity = v);
        y = slider(g, 634, y - 2, 174, "Particle Intensity", c.pIntensity, 0, 1.5f, v -> c.pIntensity = v);
        y = slider(g, 634, y - 2, 174, "Particle Size", c.pSize, .5f, 2, v -> c.pSize = v);
        slider(g, 634, y - 2, 174, "Particle Opacity", c.pOpacity, 0, 1, v -> c.pOpacity = v);
        button(g, 627, 410, 90, 17, "Dir: " + DIRECTIONS[c.pDirection], false, () -> c.pDirection = (c.pDirection + 1) % DIRECTIONS.length);
        button(g, 725, 410, 90, 17, "Seasonal: " + (c.seasonal ? "ON" : "OFF"), c.seasonal, () -> {
            previousId = current(); previous = theme(); fade = 0; c.seasonal = !c.seasonal;
        });
        button(g, 632, 431, 180, 22, trying < 0 && current() == selectedTheme ? "Applied" : "Apply Theme", true, () -> apply(selectedTheme));
    }

    private void stopTrying() {
        if (trying < 0) return;
        previousId = trying;
        previous = theme();
        trying = -1;
        fade = 0;
    }

    /** The real menu pieces drawn small, in the chosen theme, without applying it. */
    private void livePreview(GuiGraphics g, int id, float x, float y, float w) {
        int was = trying, hitCount = hits.size(), sliderCount = sliders.size();
        float wasX = mx, wasY = my, wasPixel = Ui.pixelScale, wasFade = fade, k = w / VW;
        Themes.Theme wasPrevious = previous;
        trying = id; previous = null; fade = 1; mx = my = -999;
        Ui.pixelScale *= k;
        Config c = Config.get;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(k, k);
        Ui.fill(g, 0, 0, VW, VH, 30, 0xFF000000 | Themes.mix(theme().top(), UiTheme.PANEL, .5f));
        if (c.backdrop) Themes.art(g, id, 0, 4, VW, VH - 8, c.menuOpacity * .6f);
        sidebar(g);
        g.pose().translate(217.5f - 153 * .84f, 70.5f - 15 * .84f);
        g.pose().scale(.84f, .84f);
        panel(g, 153, 15, 470, 442);
        panel(g, 635, 15, 184, 442);
        title(g, theme().name(), 175, 35, 2.6f, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) button(g, 175 + i * 148, 110, 136, 50, i == 0 ? "Selected" : "Button", i == 0, () -> {});
        float yy = 200;
        for (int i = 0; i < 3; i++) {
            Ui.fill(g, 175, yy, 420, 8, 4, 0xFF2C1C46);
            Ui.fill(g, 175, yy, 300 - i * 80, 8, 4, accent());
            Ui.fill(g, 465 - i * 80, yy - 6, 20, 20, 10, 0xFFFFFFFF);
            yy += 50;
        }
        Themes.corners(g, theme(), VW, VH, 1);
        Themes.particles(g, theme(), VW, VH);
        g.pose().popMatrix();
        while (hits.size() > hitCount) hits.remove(hits.size() - 1);
        while (sliders.size() > sliderCount) sliders.remove(sliders.size() - 1);
        trying = was; previous = wasPrevious; fade = wasFade; mx = wasX; my = wasY; Ui.pixelScale = wasPixel;
    }

    private void apply(int id) {
        trying = -1;
        previousId = current();
        previous = theme();
        fade = 0;
        Config.get.menuTheme = id;
        Config.get.glass = false;
        Config.get.style = 1;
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
        int cols = 4, rows = 5;
        scrollbar(g, rows, (list.size() + cols - 1) / cols);
        for (int i = scroll * cols; i < Math.min(list.size(), (scroll + rows) * cols); i++) {
            Catalog.Sky s = list.get(i);
            float x = 159 + (i % cols) * 113, y = 89 + (i / cols - scroll) * 67;
            boolean on = selectedSky == s.id();
            frame(g, "sky" + s.id(), x, y, 108, 63, on);
            Ui.sky(g, x + 2, y + 2, 104, 46, s.id(), thumb, 1);
            Ui.centered(g, Ui.width(s.name()) > 106 ? s.name().split(" ")[0] : s.name(), x + 54, y + 51, 0xFFFFFFFF);
            if (c.sky == s.id()) { Ui.fill(g, x + 93, y + 4, 11, 11, 6, 0xFFFFFFFF); Ui.fill(g, x + 96, y + 7, 5, 5, 3, accent()); }
            hits.add(new Hit(x, y, 108, 63, () -> { selectedSky = s.id(); picked = System.currentTimeMillis(); Sounds.ui(Sounds.SELECT); }));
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
        Ui.text(g, "Stars", 635, 403, 0xFFFFFFFF);
        toggle(g, 672, 400, c.stars, () -> c.stars = !c.stars);
        Ui.text(g, "Clouds", 718, 403, 0xFFFFFFFF);
        var options = minecraft.options;
        toggle(g, 781, 400, options.cloudStatus().get() != CloudStatus.OFF, () -> {
            options.cloudStatus().set(options.cloudStatus().get() == CloudStatus.OFF ? CloudStatus.FANCY : CloudStatus.OFF);
            options.save();
        });
        button(g, 634, 422, 176, 28, c.sky == s.id() ? "Applied" : "Apply Sky", true, () -> c.sky = s.id());
    }

    private void wrap(GuiGraphics g, String text, float x, float y, int max) {
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (Ui.width(next) > max && !line.isEmpty()) { Ui.text(g, line, x, y, LAVENDER); y += 10; line = word; }
            else line = next;
        }
        Ui.text(g, line, x, y, LAVENDER);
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
        if ((tab < 3 || tab == 10) && query.length() < 30) { query += ch; scroll = 0; page = 0; return true; }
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
    public void removed() { trying = -1; Config.save(); }
    @Override
    public boolean isPauseScreen() { return false; }
}
