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
    private double grabX, grabY, mouseX, mouseY;
    private float target = Config.get.card.scale;
    private long last = System.nanoTime();

    CardPlaceScreen(Screen back) { super(Component.literal("Place music card")); this.back = back; }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Ui.pixelScale = (float) minecraft.getWindow().getGuiScale();
        g.fill(0, 0, width, height, 0x50000000);
        resize();
        box = NowPlaying.place(g);
        Ui.moving = false;
        if (dragging) Ui.outline(g, box[0] - 3, box[1] - 3, box[2] + 6, box[3] + 6, 12, 0xCCFFFFFF);
        float cx = width / 2f, y = height / 2f;
        Ui.centered(g, "Drag to move, scroll over the card to resize. Size: " + Math.round(Config.get.card.scale * 100) + "%", cx, y - 24, 0xFFFFFFFF);
        button(g, cx - 158, y, "Reset Position", mx, my);
        button(g, cx - 50, y, "Reset Scale", mx, my);
        button(g, cx + 58, y, "Done", mx, my);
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
        float cx = width / 2f, top = height / 2f;
        if (y >= top && y < top + 22) { // the buttons sit above the card
            if (x >= cx - 158 && x < cx - 58) { c.anchor = 0; c.x = .5f; c.y = .1f; Config.save(); return true; }
            if (x >= cx - 50 && x < cx + 50) { target = 1; return true; }
            if (x >= cx + 58 && x < cx + 158) { onClose(); return true; }
        }
        if (over(x, y)) {
            dragging = true;
            mouseX = x;
            mouseY = y;
            grabX = x - box[0];
            grabY = y - box[1];
            return true;
        }
        return super.mouseClicked(e, doubled);
    }

    private boolean over(double x, double y) { return x >= box[0] && x < box[0] + box[2] && y >= box[1] && y < box[1] + box[3]; }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (dragging || over(x, y)) target = fit(target * (float) Math.pow(1.06, sy));
        return true; // nothing underneath ever scrolls
    }

    /** Within the limits, and never bigger than the screen. */
    private float fit(float s) {
        NowPlaying.Card c = Config.get.card;
        float max = Math.min(NowPlaying.MAX_SCALE, Math.min(width / c.width, height / NowPlaying.height(c)));
        return Math.max(NowPlaying.MIN_SCALE, Math.min(max, s));
    }

    /** Eases towards the scrolled size, keeping the grabbed spot under the mouse. */
    private void resize() {
        NowPlaying.Card c = Config.get.card;
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1.0e9f);
        last = now;
        if (c.scale == target) return;
        float next = c.scale + (target - c.scale) * (1 - (float) Math.exp(-dt * 18));
        boolean done = Math.abs(target - next) < .002f;
        if (done) next = target;
        float ratio = next / c.scale;
        c.scale = next;
        if (dragging) {
            grabX *= ratio;
            grabY *= ratio;
            move(box[2] * ratio, box[3] * ratio);
        }
        Ui.moving = !done; // sharp text is rebuilt once the size settles
        if (done) Config.save();
    }

    private void move(float w, float h) {
        NowPlaying.Card c = Config.get.card;
        c.anchor = 8; // stored as fractions of the free space, so it survives resolution changes
        c.x = (float) Math.max(0, Math.min(1, (mouseX - grabX) / Math.max(1, width - w)));
        c.y = (float) Math.max(0, Math.min(1, (mouseY - grabY) / Math.max(1, height - h)));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!dragging) return super.mouseDragged(e, dx, dy);
        mouseX = e.x();
        mouseY = e.y();
        move(box[2], box[3]);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging) { dragging = false; Config.save(); }
        return super.mouseReleased(e);
    }

    @Override public void onClose() { Config.get.card.scale = target; Config.save(); minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
