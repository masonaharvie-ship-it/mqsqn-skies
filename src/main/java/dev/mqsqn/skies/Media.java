package dev.mqsqn.skies;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Reads what the Spotify desktop app is playing from the operating system. No account, key or Premium. */
final class Media {
    record Track(String title, String artist, String album, double position, double duration, boolean playing, long at) {
        String key() { return title + "\u0000" + artist; }
        double now() {
            double p = position + (playing ? (System.nanoTime() - at) / 1.0e9 : 0);
            return duration > 0 ? Math.min(p, duration) : p;
        }
    }

    private static final String OS = System.getProperty("os.name", "").toLowerCase();
    private static volatile boolean wanted;
    private static volatile Thread thread;
    private static volatile Process process;
    static volatile Track track;
    static volatile String status = "Off";

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> kill()));
    }

    static void setRunning(boolean on) {
        if (on == wanted) return;
        wanted = on;
        if (!on) { kill(); track = null; status = "Off"; return; }
        if (!OS.contains("win") && !OS.contains("mac")) { status = "Automatic detection needs Windows or macOS"; return; }
        status = "Looking for Spotify...";
        Thread t = new Thread(Media::run, "mqsqnskies-media");
        t.setDaemon(true);
        thread = t;
        t.start();
    }

    private static void kill() {
        Process p = process;
        if (p != null) p.destroy();
    }

    private static boolean alive() { return wanted && thread == Thread.currentThread(); }

    private static void run() {
        while (alive()) {
            try {
                if (OS.contains("win")) windows(); else mac();
            } catch (Exception e) {
                status = "Could not read media info (see game log)";
                System.err.println("[mqsqnskies] media: " + e);
            }
            try { Thread.sleep(OS.contains("win") ? 5000 : 1000); } catch (InterruptedException e) { return; }
        }
    }

    // Windows' own media session list (the same data as the volume flyout). No double quotes in this script:
    // it is passed as one command-line argument.
    private static final String SCRIPT = """
        $ErrorActionPreference = 'SilentlyContinue'
        [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
        Add-Type -AssemblyName System.Runtime.WindowsRuntime
        $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
        function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $null = $t.Wait(3000); $t.Result }
        $M = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
        $P = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
        $mgr = Await ($M::RequestAsync()) $M
        $inv = [System.Globalization.CultureInfo]::InvariantCulture
        while (Get-Process -Id PARENT) {
          $s = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
          if ($s) {
            $p = Await ($s.TryGetMediaPropertiesAsync()) $P
            $t = $s.GetTimelineProperties()
            $i = $s.GetPlaybackInfo()
            $age = ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalSeconds
            $f = @($p.Title, $p.Artist, $p.AlbumTitle, $t.Position.TotalSeconds.ToString($inv), $t.EndTime.TotalSeconds.ToString($inv), [string]$i.PlaybackStatus, $age.ToString($inv))
            $f = $f | ForEach-Object { ([string]$_) -replace '\\s', ' ' }
            [Console]::Out.WriteLine([string]::Join([string][char]9, [string[]]$f))
          } else { [Console]::Out.WriteLine('NONE') }
          [Console]::Out.Flush()
          Start-Sleep -Milliseconds 500
        }
        """;

    private static void windows() throws Exception {
        String script = SCRIPT.replace("PARENT", Long.toString(ProcessHandle.current().pid()));
        Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
            .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        process = p;
        p.getOutputStream().close();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (alive() && (line = in.readLine()) != null) accept(line);
        } finally {
            p.destroy();
        }
        if (alive()) { track = null; status = "Media reader stopped, retrying"; }
    }

    private static void mac() throws Exception {
        String script = String.join("\n",
            "if application \"Spotify\" is running then",
            "tell application \"Spotify\"",
            "set d to character id 9",
            "return (name of current track) & d & (artist of current track) & d & (album of current track) & d & (player position as text) & d & (((duration of current track) / 1000) as text) & d & (player state as text) & d & \"0\"",
            "end tell",
            "end if",
            "return \"NONE\"");
        Process p = new ProcessBuilder(List.of("osascript", "-e", script)).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        process = p;
        String line = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        p.waitFor(5, TimeUnit.SECONDS);
        if (alive()) accept(line);
    }

    static void accept(String line) {
        String[] f = line.split("\t", -1);
        if (f.length < 7 || f[0].isBlank()) {
            track = null;
            status = "Waiting for the Spotify desktop app to play something";
            return;
        }
        try {
            boolean playing = f[5].equalsIgnoreCase("playing");
            double pos = num(f[3]), dur = num(f[4]);
            if (playing) pos += Math.max(0, num(f[6]));
            Track old = track;
            // keep the smooth clock unless the song or position really changed
            if (old != null && playing && old.playing && old.title.equals(f[0]) && old.artist.equals(f[1])
                    && Math.abs(old.now() - pos) < .35) return;
            track = new Track(f[0], f[1], f[2], pos, dur, playing, System.nanoTime());
            status = "Connected";
        } catch (NumberFormatException e) {
            status = "Spotify sent an unreadable position";
        }
    }

    private static double num(String s) { return Double.parseDouble(s.replace(',', '.')); }
}
