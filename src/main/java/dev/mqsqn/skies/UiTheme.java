package dev.mqsqn.skies;

import net.minecraft.client.gui.GuiGraphics;

/** The one look shared by every MQSQN screen. A menu theme applied by the player only changes the accent. */
final class UiTheme {
    static final int TEXT = 0xFFFFFFFF, MUTED = 0xFFD9C8F5, PANEL = 0x180933, TRACK = 0xFF2C1C46;

    static int accent() {
        return Config.get.glass ? 0xFFA855F7 : 0xFF000000 | Themes.ALL[SkiesScreen.current()].accent();
    }

    /** Glass box with a neon border. */
    static void box(GuiGraphics g, float x, float y, float w, float h, float r, int fill) {
        box(g, x, y, w, h, r, fill, accent(), 1);
    }

    static void box(GuiGraphics g, float x, float y, float w, float h, float r, int fill, int accent, float edge) {
        int light = Themes.mix(accent, 0xFFFFFF, .18f);
        if (edge > .5f) Ui.halo(g, x, y, w, h, r, 7, Themes.rgb(accent, .4f * edge));
        Ui.fill(g, x, y, w, h, r, fill);
        Ui.outline(g, x, y, w, h, r, Themes.rgb(light, edge));
        if (edge > .5f) Ui.outline(g, x + .7f, y + .7f, w - 1.4f, h - 1.4f, r - .7f, Themes.rgb(light, .6f * edge));
    }
}
