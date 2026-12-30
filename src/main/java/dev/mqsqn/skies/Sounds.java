package dev.mqsqn.skies;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

final class Sounds {
    static final String[] PAYMENT = {"cash_register", "coin_drop", "xp", "level_up", "digital_chime", "magical_bell",
        "piano", "anime", "retro_arcade", "jackpot", "diamond", "glass_ping", "deep_bass", "soft_pop", "epic"};
    static final String[] UI = {"ui_open", "ui_close", "ui_tab", "ui_click", "ui_hover", "ui_select"};
    static final String[] UI_NAMES = {"Menu opening", "Menu closing", "Section switching", "Button click", "Button hover", "Sky / theme select"};
    static final int OPEN = 0, CLOSE = 1, TAB = 2, CLICK = 3, HOVER = 4, SELECT = 5;
    private static long lastHover;

    static void ui(int which) {
        Config c = Config.get;
        if (!c.uiOn[which]) return;
        if (which == HOVER) {
            long now = System.currentTimeMillis();
            if (now - lastHover < 90) return;
            lastHover = now;
        }
        play(UI[which], c.uiVolume[which], 1);
    }

    static String next(String current, int step) {
        int i = java.util.Arrays.asList(PAYMENT).indexOf(current);
        return PAYMENT[Math.floorMod(i + step, PAYMENT.length)];
    }

    static void play(String name, float volume, float pitch) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("mqsqnskies", name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
}
