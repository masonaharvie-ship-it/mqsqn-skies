package dev.mqsqn.skies;

import java.util.ArrayDeque;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/** Payment detection, tiers and the animated popup. */
final class Alerts {
    private static final ArrayDeque<Payment> queue = new ArrayDeque<>();
    private static Payment current;
    private static long start, lastAt;
    private static String last = "";

    static void chat(String message) {
        Config c = Config.get;
        Payment p = Payment.parse(message);
        if (p == null || !c.payments) return;
        long now = System.currentTimeMillis();
        if (message.equals(last) && now - lastAt < 750) return;
        last = message; lastAt = now;
        handle(p);
    }

    static int tier(double v) {
        Config c = Config.get;
        return v >= c.legendaryAt ? 3 : v >= c.epicAt ? 2 : v >= c.enhancedAt ? 1 : 0;
    }

    static void handle(Payment p) {
        Config c = Config.get;
        if (c.popup && p.amount() >= c.popupMin) {
            Skins.face(p.player()); // start loading early
            if (queue.size() < 10) queue.add(p);
        } else if (p.amount() >= c.soundMin) Sounds.play(c.sound, c.volume, c.pitch);
    }

    static void draw(GuiGraphics g, int width, int height) {
        Config c = Config.get;
        long now = System.currentTimeMillis();
        if (current != null && now - start > c.popupSeconds * 1000) current = null;
        if (current == null) {
            current = queue.poll();
            if (current == null) return;
            start = now;
            Sounds.play(tier(current.amount()) == 3 ? "legendary" : c.bigSound, c.volume, c.pitch);
        }
        int tier = tier(current.amount());
        float t = (now - start) / 1000f;
        float a = Math.max(0, Math.min(1, Math.min(t / .25f, (c.popupSeconds - t) / .5f))) * c.popupOpacity;
        if (a < .03f) return;
        int accent = tier == 3 ? 0xFFC93C : tier == 2 ? 0xD04BFF : 0x9B30FF;
        float in = 1 - (float) Math.pow(1 - Math.min(1, t / .5f), 3);
        float scale = c.popupScale * Math.min(1, height / 300f) * (tier == 3 ? 1.2f : 1) * (.7f + .3f * in);
        if (tier >= 2) g.fill(0, 0, width, height, col(0, a * .4f));

        g.pose().pushMatrix();
        g.pose().translate(width / 2f, c.popupTop ? 70 * scale : height / 2f);
        g.pose().scale(scale, scale);
        Ui.pixelScale = scale * (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        Ui.glow(g, -120, -55, 240, 110, 12, col(accent, a));
        Ui.fill(g, -120, -55, 240, 110, 12, col(0x0D0518, a * .9f));
        Ui.outline(g, -120, -55, 240, 110, 12, col(accent, a));

        Random r = new Random(7);
        int count = Math.round((20 + tier * 25) * c.popupParticles);
        for (int i = 0; i < count; i++) {
            double angle = r.nextDouble() * 6.283, speed = 60 + r.nextDouble() * 140;
            float life = 1 - t / 1.8f;
            if (life <= 0) break;
            float d = (float) (speed * (1 - Math.exp(-t * 2.5)) / 1.2);
            Ui.particle(g, (float) Math.cos(angle) * d, (float) Math.sin(angle) * d + t * t * 14, 3 + r.nextFloat() * 4, 1,
                col(i % 3 == 0 ? 0xFFD45A : accent, a * life));
        }

        String head = tier == 3 ? "LEGENDARY PAYMENT" : "PAYMENT RECEIVED";
        Ui.centered(g, head, 0, -45, col(accent, a));
        float faceX = -105 - (1 - in) * 40;
        int[] face = Skins.face(current.player());
        if (face.length == 64) {
            for (int i = 0; i < 64; i++) {
                int x = Math.round(faceX) + (i % 8) * 6, y = -24 + (i / 8) * 6;
                g.fill(x, y, x + 6, y + 6, col(face[i] & 0xFFFFFF, a));
            }
        } else { // fallback: the initial
            Ui.fill(g, faceX, -24, 48, 48, 8, col(accent, a * .6f));
            Ui.centered(g, current.player().replace(".", "").substring(0, 1).toUpperCase(), faceX + 24, -4, col(0xFFFFFF, a));
        }
        Ui.text(g, current.player(), -45 + (1 - in) * 60, -18, col(0xFFFFFF, a));
        float k = 1 - (float) Math.pow(1 - Math.min(1, Math.max(0, (t - .3f) / 1.2f)), 3);
        String shown = k >= 1 ? current.shown() : Payment.format(current.amount() * k);
        float big = Math.min(2.4f, 155f / Math.max(1, Ui.width(current.shown())));
        g.pose().pushMatrix();
        g.pose().translate(-45, 0);
        g.pose().scale(big, big);
        Ui.text(g, shown, 0, 0, col(tier == 3 ? 0xFFD45A : 0x7CFF8A, a));
        g.pose().popMatrix();
        g.pose().popMatrix();
    }

    private static int col(int rgb, float a) { return (rgb & 0xFFFFFF) | Math.round(Math.max(.02f, Math.min(1, a)) * 255) << 24; }
}
