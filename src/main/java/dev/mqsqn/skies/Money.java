package dev.mqsqn.skies;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pulls a clean balance out of a scoreboard line, ignoring colour codes, icons and server symbols. */
final class Money {
    private static final Pattern CODES = Pattern.compile("\u00a7.");
    private static final Pattern AMOUNT = Pattern.compile("(?:money|balance|\\$)\\D*?(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kmbt](?![a-z]))?");
    private static final String SMALL = "\u1d00\u0299\u1d04\u1d07\u1d0b\u029f\u1d0d\u0274\u1d0f\u1d1b\u028f"; // small capitals
    private static final String PLAIN = "abceklmnoty";

    /** "$11.7B", or null if the line does not hold a balance. */
    static String read(String line) {
        String s = Normalizer.normalize(CODES.matcher(line).replaceAll(""), Normalizer.Form.NFKC);
        for (int i = 0; i < SMALL.length(); i++) s = s.replace(SMALL.charAt(i), PLAIN.charAt(i));
        Matcher m = AMOUNT.matcher(s.toLowerCase(java.util.Locale.ROOT));
        if (!m.find()) return null;
        BigDecimal v = new BigDecimal(m.group(1).replace(",", ""));
        String unit = m.group(2) == null ? "" : m.group(2).toUpperCase(java.util.Locale.ROOT);
        if (unit.isEmpty()) {
            String[] units = {"", "K", "M", "B", "T"};
            int u = 0;
            while (v.compareTo(BigDecimal.valueOf(1000)) >= 0 && u < 4) { v = v.movePointLeft(3); u++; }
            unit = units[u];
        }
        return "$" + v.setScale(2, RoundingMode.DOWN).stripTrailingZeros().toPlainString() + unit;
    }
}
