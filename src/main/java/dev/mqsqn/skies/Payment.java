package dev.mqsqn.skies;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure parsing, no Minecraft classes. */
public record Payment(String player, double amount, String shown) {
    // Whole line must match, so "<name> x paid you $1" typed in chat is ignored.
    private static final Pattern LINE = Pattern.compile(
        "^(\\.?[A-Za-z0-9_]{1,16}) paid you \\$([0-9][0-9,]*(?:\\.[0-9]+)?)([KkMmBb]?)\\.?$");

    public static Payment parse(String message) {
        if (message == null) return null;
        Matcher m = LINE.matcher(message.replaceAll("\u00a7.", "").trim());
        if (!m.matches()) return null;
        double v = amount(m.group(2) + m.group(3));
        return v > 0 ? new Payment(m.group(1), v, "$" + m.group(2) + m.group(3).toUpperCase()) : null;
    }

    /** "1,500", "2.5M", "$1b". Returns -1 if unreadable. */
    public static double amount(String s) {
        s = s.trim().replace(",", "").replace("$", "").toUpperCase();
        double mult = s.endsWith("K") ? 1e3 : s.endsWith("M") ? 1e6 : s.endsWith("B") ? 1e9 : 1;
        if (mult > 1) s = s.substring(0, s.length() - 1);
        return s.matches("[0-9]+(\\.[0-9]+)?") ? Double.parseDouble(s) * mult : -1;
    }

    public static String format(double v) {
        String[] u = {"", "K", "M", "B"};
        int i = 0;
        while (v >= 1000 && i < 3) { v /= 1000; i++; }
        String n = String.format(java.util.Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + u[i];
    }
}
