package dev.mqsqn.skies;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Eight dance slots around the crosshair: hold the key, point, let go (or click). */
final class EmoteWheelScreen extends Screen {
    private int over = -1;

    EmoteWheelScreen() { super(Component.literal("Emote wheel")); }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float delta) {}
    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float cx = width / 2f, cy = height / 2f, r = Math.min(width, height) * .32f;
        double dx = mouseX - cx, dy = mouseY - cy;
        over = dx * dx + dy * dy < 400 ? -1 : (int) Math.floorMod(Math.round(Math.atan2(dx, -dy) / (Math.PI / 4)), 8L);
        Ui.pixelScale = (float) minecraft.getWindow().getGuiScale();
        int accent = Themes.ALL[SkiesScreen.current()].accent();
        for (int i = 0; i < 8; i++) {
            float x = cx + (float) Math.sin(i * Math.PI / 4) * r, y = cy - (float) Math.cos(i * Math.PI / 4) * r;
            String name = Config.get.dances.slots[i];
            Ui.fill(g, x - 42, y - 13, 84, 26, 8, Themes.rgb(i == over ? accent : 0x1A0C30, .85f));
            Ui.outline(g, x - 42, y - 13, 84, 26, 8, Themes.rgb(accent, 1));
            Ui.centered(g, name == null ? "empty" : name, x, y - 4, 0xFFFFFFFF);
        }
        Ui.centered(g, "Only you see dances", cx, cy - 4, 0xFFC9A8F5);
    }

    private void choose() {
        String name = over < 0 ? null : Config.get.dances.slots[over];
        minecraft.setScreen(null);
        if (name != null) Emotes.play(name);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) { choose(); return true; }

    @Override
    public boolean keyReleased(KeyEvent e) {
        if (Emotes.wheel.matches(e) && over >= 0) { choose(); return true; }
        return super.keyReleased(e);
    }
}
