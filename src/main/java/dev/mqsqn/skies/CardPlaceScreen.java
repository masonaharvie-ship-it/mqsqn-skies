package dev.mqsqn.skies;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the music card anywhere. Playback buttons are inactive here. */
final class CardPlaceScreen extends Screen {
    private final Screen back;
    private float[] box = new float[4];
    private boolean dragging;
    private double grabX, grabY;

    CardPlaceScreen(Screen back) { super(Component.literal("Place music card")); this.back = back; }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Ui.pixelScale = (float) minecraft.getWindow().getGuiScale();
        g.fill(0, 0, width, height, 0x50000000);
        box = NowPlaying.place(g);
        if (dragging) Ui.outline(g, box[0] - 3, box[1] - 3, box[2] + 6, box[3] + 6, 12, 0xCCFFFFFF);
        float cx = width / 2f, y = height / 2f;
        Ui.centered(g, "Drag the card anywhere. It saves when you let go.", cx, y - 24, 0xFFFFFFFF);
        button(g, cx - 104, y, "Reset Position", mx, my);
        button(g, cx + 4, y, "Done", mx, my);
    }

    private void button(GuiGraphics g, float x, float y, String label, int mx, int my) {
        boolean over = mx >= x && mx < x + 100 && my >= y && my < y + 22;
        Ui.fill(g, x, y, 100, 22, 7, over ? 0xE06A3AC0 : 0xC02C1C55);
        Ui.outline(g, x, y, 100, 22, 7, 0xFFC9A8F5);
        Ui.centered(g, label, x + 50, y + 7, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        NowPlaying.Card c = Config.get.card;
        double x = e.x(), y = e.y();
        if (x >= box[0] && x < box[0] + box[2] && y >= box[1] && y < box[1] + box[3]) {
            dragging = true;
            grabX = x - box[0];
            grabY = y - box[1];
            return true;
        }
        float cx = width / 2f, top = height / 2f;
        if (y >= top && y < top + 22) {
            if (x >= cx - 104 && x < cx - 4) { c.anchor = 0; c.x = .5f; c.y = .1f; Config.save(); return true; }
            if (x >= cx + 4 && x < cx + 104) { onClose(); return true; }
        }
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!dragging) return super.mouseDragged(e, dx, dy);
        NowPlaying.Card c = Config.get.card;
        c.anchor = 8; // stored as fractions of the free space, so it survives resolution changes
        c.x = (float) Math.max(0, Math.min(1, (e.x() - grabX) / Math.max(1, width - box[2])));
        c.y = (float) Math.max(0, Math.min(1, (e.y() - grabY) / Math.max(1, height - box[3])));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging) { dragging = false; Config.save(); }
        return super.mouseReleased(e);
    }

    @Override public void onClose() { Config.save(); minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
