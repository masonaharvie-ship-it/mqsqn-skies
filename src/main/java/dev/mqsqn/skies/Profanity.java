package dev.mqsqn.skies;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** English profanity masking. The word list is ROT13 so the source stays readable. */
final class Profanity {
    private static final Set<String> WORDS = new HashSet<>(), SQUASHED = new HashSet<>();
    private static final String ANY = rot("shpx") + "|" + rot("fuvg");
    // a word may contain leet symbols or be pre-starred
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}@$*]+(?:'[\\p{L}]+)?");

    static {
        String[] stems = "shpx fuvg ovgpu phag qvpx pbpx chffl onfgneq nffubyr nff qnza juber fyhg cvff cevpx gjng jnax obyybpxf avttn avttre snttbg ergneq ubr tbqqnza chffvrf".split(" ");
        for (String s : stems) {
            String w = rot(s);
            for (String end : new String[] {"", "s", "es", "ed", "er", "ers", "ing", "in", "y", "az", "as",
                    w.substring(w.length() - 1) + "ing", w.substring(w.length() - 1) + "in", w.substring(w.length() - 1) + "y"}) {
                WORDS.add(w + end);
                SQUASHED.add(squash(w + end));
            }
        }
        // harmless words the endings above would otherwise catch
        for (String ok : new String[] {"assed", "hoed", "hoer", "cocky", "dicky", "asas", "asing", "damas"}) { WORDS.remove(ok); }
    }

    private static String rot(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) b.append(c >= 'a' && c <= 'z' ? (char) ('a' + (c - 'a' + 13) % 26) : c);
        return b.toString();
    }
    private static String squash(String s) { return s.replaceAll("(.)\\1+", "$1"); }

    static boolean bad(String token) {
        String t = token.toLowerCase(java.util.Locale.ROOT).replace('@', 'a').replace('$', 's').replace('0', 'o')
            .replace('1', 'i').replace('3', 'e').replace("'", "");
        if (WORDS.contains(t) || t.matches(".*(" + ANY + ").*") && !t.startsWith("shitake")) return true;
        if (t.matches(".*(.)\\1\\1.*")) {
            String q = squash(t);
            return SQUASHED.contains(q) || q.matches(".*(" + ANY + ").*");
        }
        return false;
    }

    static String censor(String line, boolean three) {
        Matcher m = TOKEN.matcher(line);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String w = m.group();
            String repl = w;
            if (bad(w)) repl = three ? "***" : w.charAt(0) + "*".repeat(Math.max(2, w.length() - 1));
            m.appendReplacement(out, Matcher.quoteReplacement(repl));
        }
        m.appendTail(out);
        return out.toString();
    }
}
