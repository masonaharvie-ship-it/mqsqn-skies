package dev.mqsqn.skies;

/**
 * Turns Windows' occasional timeline samples into a continuous playback position. Pure Java.
 * Windows only refreshes the timeline now and then, so "now minus last update" wrongly counts
 * paused time. This keeps its own clock and only re-anchors on a sample it has not seen.
 */
final class SyncClock {
    private String song = "";
    private double pos, raw = -1;
    private long at, stamp = -1, resumedAt;
    private boolean playing;

    double estimate(long now) { return playing ? pos + (now - at) / 1000.0 : pos; }

    /** stampMs: when Windows took the sample (0 = the reading is live). Returns the position at nowMs. */
    double update(String newSong, double newRaw, long stampMs, boolean nowPlaying, double duration, long nowMs) {
        boolean sameSong = newSong.equals(song);
        boolean fresh = stampMs <= 0 || stampMs != stamp || Math.abs(newRaw - raw) > .001;
        double est = estimate(nowMs), p;
        if (sameSong && nowPlaying && !playing) resumedAt = nowMs;
        if (!sameSong) {
            resumedAt = 0;
            double age = stampMs > 0 && nowPlaying ? Math.max(0, (nowMs - stampMs) / 1000.0) : 0;
            if (!song.isEmpty() && !fresh) p = 0;                  // timeline still belongs to the last song
            else if (!song.isEmpty() && age > 15) p = newRaw;
            else p = duration > 0 && newRaw + age > duration ? newRaw : newRaw + age;
        } else if (fresh) {
            long from = stampMs >= resumedAt - 1500 ? stampMs : resumedAt;
            p = newRaw + (nowPlaying && stampMs > 0 ? Math.max(0, (nowMs - from) / 1000.0) : 0);
            if (nowPlaying && playing && Math.abs(p - est) < .3) p = est; // ignore jitter
        } else p = est;
        song = newSong; raw = newRaw; stamp = stampMs; playing = nowPlaying; pos = p; at = nowMs;
        return p;
    }
}
