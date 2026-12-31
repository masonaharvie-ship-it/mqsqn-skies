package dev.mqsqn.skies;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** LRC parsing and song matching. Pure Java. */
final class LrcText {
    /** words: start time of each word if the file has word timings, otherwise null. */
    record Line(double time, String text, double[] words) {}

    private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
    private static final Pattern WORD = Pattern.compile("<(\\d+):(\\d+(?:\\.\\d+)?)>\\s*([^<\\s]+)?");

    private static double seconds(Matcher m) { return Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2)); }

    static List<Line> parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\\R")) {
            Matcher m = STAMP.matcher(raw);
            List<Double> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) { times.add(seconds(m)); end = m.end(); }
            String body = raw.substring(end);
            String text = body.replaceAll("<\\d+:[\\d.]+>", "").strip();
            double[] words = null;
            if (times.size() == 1 && !text.isEmpty()) {
                Matcher w = WORD.matcher(body);
                List<Double> starts = new ArrayList<>();
                while (w.find()) if (w.group(3) != null) starts.add(seconds(w));
                if (starts.size() == text.split("\\s+").length) words = starts.stream().mapToDouble(Double::doubleValue).toArray();
            }
            for (double time : times) out.add(new Line(time, text, words));
        }
        out.sort(java.util.Comparator.comparingDouble(Line::time));
        return out;
    }

    static String norm(String s) {
        String t = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKD).replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
        t = t.replaceAll("\\s+-\\s+.*(remaster|version|edit|mix|live|mono|stereo).*$", "")
             .replaceAll("\\s*[(\\[](feat|ft|with)\\b[^)\\]]*[)\\]]", "")
             .replaceAll("\\s*[(\\[][^)\\]]*(remaster|version)[^)\\]]*[)\\]]", "");
        return t.replace("&", "and").replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** True only when both the title and the artist clearly agree. */
    static boolean matches(String title, String artist, String otherTitle, String otherArtist) {
        String t = norm(title), a = norm(artist), ot = norm(otherTitle), oa = norm(otherArtist);
        return !t.isEmpty() && !a.isEmpty() && !oa.isEmpty() && t.equals(ot) && (a.contains(oa) || oa.contains(a));
    }
}
