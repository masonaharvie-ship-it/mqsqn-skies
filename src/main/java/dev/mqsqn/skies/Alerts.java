package dev.mqsqn.skies;

/** Plays the chosen sound when an incoming payment reaches the minimum. */
final class Alerts {
    private static String last = "";
    private static long lastAt;

    static void chat(String message) {
        Config c = Config.get;
        Payment p = Payment.parse(message);
        if (p == null || !c.payments || p.amount() < c.soundMin) return;
        long now = System.currentTimeMillis();
        if (message.equals(last) && now - lastAt < 750) return;
        last = message; lastAt = now;
        Sounds.play(c.sound, c.volume, 1);
    }
}
