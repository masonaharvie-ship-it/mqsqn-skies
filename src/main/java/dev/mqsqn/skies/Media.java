package dev.mqsqn.skies;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;

/** The one connection to Spotify, shared by the lyrics and the card. No account, key or Premium. */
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
    // diagnostics
    static volatile boolean processSeen, sessionSeen, shuffle;
    static volatile String sessions = "none yet", playback = "-", error = "none", artStatus = "none yet", repeat = "None";
    static volatile long lastSeen, lastLine;
    static volatile byte[] art;
    static volatile String artKey = "";
    static volatile int artVersion;
    private static final SyncClock CLOCK = new SyncClock();
    private static String artAlbum = "", songKey = "";
    private static long songSince;
    static volatile String clockInfo = "-";

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> kill()));
    }

    static void setRunning(boolean on) {
        if (on) fallbackArt();
        if (on == wanted) {
            // a reader that has gone silent is restarted
            if (on && process != null && OS.contains("win") && System.currentTimeMillis() - lastLine > 20000) {
                lastLine = System.currentTimeMillis();
                kill();
            }
            return;
        }
        wanted = on;
        if (!on) { kill(); clear(); status = "Off"; return; }
        if (!OS.contains("win") && !OS.contains("mac")) { status = "Automatic detection needs Windows or macOS"; return; }
        status = "Starting the media reader...";
        lastLine = System.currentTimeMillis();
        Thread t = new Thread(Media::run, "mqsqnskies-media");
        t.setDaemon(true);
        thread = t;
        t.start();
    }

    private static void clear() { track = null; sessionSeen = false; playback = "-"; }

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
                error = e.toString();
                status = "Could not read media info (see Diagnostics)";
                System.err.println("[mqsqnskies] media: " + e);
            }
            try { Thread.sleep(OS.contains("win") ? 4000 : 1000); } catch (InterruptedException e) { return; }
        }
    }

    /** play, next, prev, shuffle or repeat */
    static void command(String c) {
        Process p = process;
        if (!wanted || p == null) return;
        if (OS.contains("mac")) {
            String action = switch (c) {
                case "play" -> "playpause"; case "next" -> "next track"; case "prev" -> "previous track";
                case "shuffle" -> "set shuffling to not shuffling"; default -> "set repeating to not repeating";
            };
            try { new ProcessBuilder("osascript", "-e", "tell application \"Spotify\" to " + action).start(); }
            catch (IOException e) { error = e.toString(); }
            return;
        }
        try {
            OutputStream o = p.getOutputStream();
            o.write((c + "\n").getBytes(StandardCharsets.UTF_8));
            o.flush();
        } catch (IOException e) { error = e.toString(); }
    }

    // Windows' own media session list. No double quotes in this script: it is passed as one argument.
    // PowerShell ignores case in variable names, so every name here must differ by more than case.
    static final String SCRIPT = """
        $ErrorActionPreference = 'Stop'
        [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
        $tab = [string][char]9
        $inv = [System.Globalization.CultureInfo]::InvariantCulture
        function Say($fields) { [Console]::Out.WriteLine([string]::Join($tab, [string[]]$fields)); [Console]::Out.Flush() }
        function Clean($value) { ([string]$value) -replace '\\s', ' ' }
        try {
          Add-Type -AssemblyName System.Runtime.WindowsRuntime
          $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
          $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
          $propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
          $streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime]
          $repeatType = [Windows.Media.MediaPlaybackAutoRepeatMode,Windows.Media,ContentType=WindowsRuntime]
          $inputType = [Windows.Storage.Streams.IInputStream,Windows.Storage.Streams,ContentType=WindowsRuntime]
          $asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@($inputType))
        } catch { Say @('E', (Clean $_)); exit 1 }
        function Await($op, $type) { $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); if (-not $task.Wait(3000)) { throw 'Windows did not answer in time' }; $task.Result }
        $reader = New-Object System.IO.StreamReader([Console]::OpenStandardInput())
        $pending = $reader.ReadLineAsync()
        $manager = $null; $lastSong = ''; $artTries = 0; $artDue = [DateTime]::Now; $tick = 0; $running = '0'
        while (Get-Process -Id PARENT -ErrorAction SilentlyContinue) {
          try {
            if ($tick % 6 -eq 0) { $running = if (Get-Process -Name Spotify -ErrorAction SilentlyContinue) { '1' } else { '0' } }
            $tick++
            if (-not $manager) { $manager = Await ($managerType::RequestAsync()) $managerType }
            $every = @($manager.GetSessions())
            $mine = @($every | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' })
            $session = @($mine | Where-Object { [string]$_.GetPlaybackInfo().PlaybackStatus -eq 'Playing' }) + $mine | Select-Object -First 1
            $ids = Clean (($every | ForEach-Object { $_.SourceAppUserModelId }) -join ', ')
            $found = if ($session) { '1' } else { '0' }
            Say @('S', $running, $found, $ids)
            while ($pending.IsCompleted) {
              $cmd = $pending.Result
              if ($cmd -eq $null) { exit 0 }
              if ($session) {
                $state = $session.GetPlaybackInfo()
                if ($cmd -eq 'play') { $null = Await ($session.TryTogglePlayPauseAsync()) ([bool]) }
                if ($cmd -eq 'next') { $null = Await ($session.TrySkipNextAsync()) ([bool]) }
                if ($cmd -eq 'prev') { $null = Await ($session.TrySkipPreviousAsync()) ([bool]) }
                if ($cmd -eq 'shuffle') { $null = Await ($session.TryChangeShuffleActiveAsync(-not $state.IsShuffleActive)) ([bool]) }
                if ($cmd -eq 'repeat') { $null = Await ($session.TryChangeAutoRepeatModeAsync([Enum]::ToObject($repeatType, ([int]$state.AutoRepeatMode + 2) % 3))) ([bool]) }
              }
              $pending = $reader.ReadLineAsync()
            }
            if ($session) {
              $props = Await ($session.TryGetMediaPropertiesAsync()) $propsType
              $line = $session.GetTimelineProperties()
              $state = $session.GetPlaybackInfo()
              $stampMs = $line.LastUpdatedTime.ToUnixTimeMilliseconds()
              $title = Clean $props.Title
              $artist = Clean $props.Artist
              Say @('T', $title, $artist, (Clean $props.AlbumTitle), $line.Position.TotalSeconds.ToString($inv), $line.EndTime.TotalSeconds.ToString($inv), [string]$state.PlaybackStatus, '0', [string]$state.IsShuffleActive, [string]$state.AutoRepeatMode, [string]$stampMs)
              $song = $title + $tab + $artist
              if ($song -ne $lastSong) { $lastSong = $song; $artTries = 0; $artDue = [DateTime]::Now }
              if ($artTries -lt 3 -and [DateTime]::Now -ge $artDue) {
                $artTries++; $artDue = [DateTime]::Now.AddSeconds(2)
                try {
                  if ($props.Thumbnail) {
                    $winStream = Await ($props.Thumbnail.OpenReadAsync()) $streamType
                    $netStream = $asStream.Invoke($null, @($winStream))
                    $memory = New-Object System.IO.MemoryStream
                    $netStream.CopyTo($memory)
                    Say @('A', $title, $artist, [Convert]::ToBase64String($memory.ToArray()))
                    $netStream.Dispose()
                  } else { Say @('X', 'Spotify sent no artwork') }
                } catch { Say @('X', (Clean $_)) }
              }
            } else { Say @('N') }
          } catch {
            Say @('E', (Clean $_))
            $manager = $null
          }
          Start-Sleep -Milliseconds 350
        }
        """;

    private static void windows() throws Exception {
        String script = SCRIPT.replace("PARENT", Long.toString(ProcessHandle.current().pid()));
        Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
            .redirectErrorStream(true).start();
        process = p;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (alive() && (line = in.readLine()) != null) accept(line);
        } finally {
            p.destroy();
        }
        if (alive()) { clear(); status = "Media reader stopped, retrying (see Diagnostics)"; }
    }

    private static String macArtUrl = "";

    private static void mac() throws Exception {
        String script = String.join("\n",
            "if application \"Spotify\" is running then",
            "tell application \"Spotify\"",
            "set d to character id 9",
            "return (name of current track) & d & (artist of current track) & d & (album of current track) & d & (player position as text) & d & (((duration of current track) / 1000) as text) & d & (player state as text) & d & \"0\" & d & (shuffling as text) & d & (repeating as text) & d & (artwork url of current track)",
            "end tell",
            "end if",
            "return \"NONE\"");
        Process p = new ProcessBuilder("osascript", "-e", script).redirectErrorStream(true).start();
        process = p;
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        p.waitFor();
        if (!alive()) return;
        String[] f = out.split("\t", -1);
        if (p.exitValue() != 0) { accept("E\t" + out); return; }
        processSeen = sessionSeen = f.length >= 10;
        if (f.length < 10) { accept("N"); return; }
        accept("T\t" + String.join("\t", Arrays.copyOf(f, 9)));
        if (!f[9].equals(macArtUrl) && f[9].startsWith("https://")) {
            macArtUrl = f[9];
            HttpResponse<byte[]> r = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build()
                .send(HttpRequest.newBuilder(URI.create(f[9])).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() == 200) setArt(f[0] + "\u0000" + f[1], r.body(), f[2]);
        }
    }

    private static void fallbackArt() {
        Track t = track;
        if (t == null) return;
        if (!t.key().equals(songKey)) { songKey = t.key(); songSince = System.currentTimeMillis(); }
        // give Windows a few seconds to deliver its own cover first
        if (t.key().equals(artKey) || System.currentTimeMillis() - songSince < 3500) return;
        byte[] b = ArtLookup.get(t.key(), t.title(), t.artist(), t.album());
        if (b != null) setArt(t.key(), b, t.album());
    }

    private static synchronized void setArt(String key, byte[] bytes, String album) {
        // right after a skip Windows can still hand out the previous song's cover
        if (!key.equals(artKey) && Arrays.equals(bytes, art) && !album.equals(artAlbum)) return;
        artAlbum = album;
        artStatus = "received (" + bytes.length / 1024 + " KB)";
        if (key.equals(artKey) && Arrays.equals(bytes, art)) return;
        art = bytes;
        artKey = key;
        artVersion++;
    }

    /** One line from the reader. */
    static void accept(String line) {
        lastLine = System.currentTimeMillis();
        String[] f = line.replace("\uFEFF", "").split("\t", -1);
        try {
            switch (f[0]) {
                case "S" -> {
                    processSeen = f[1].equals("1");
                    sessionSeen = f[2].equals("1");
                    sessions = f[3].isBlank() ? "no app is offering media controls" : f[3];
                }
                case "N" -> {
                    clear();
                    status = processSeen ? "Spotify is open but has no media session yet" : "Waiting for the Spotify desktop app";
                }
                case "T" -> readTrack(f);
                case "A" -> {
                    Track now = track;
                    setArt(f[1] + "\u0000" + f[2], Base64.getDecoder().decode(f[3]), now == null ? "" : now.album());
                }
                case "X" -> artStatus = f[1];
                case "E" -> { error = f[1]; status = "Media reader error (see Diagnostics)"; }
                default -> { if (!line.isBlank()) error = line.strip(); } // PowerShell's own messages
            }
        } catch (RuntimeException e) {
            error = "Unreadable line: " + e.getMessage();
        }
    }

    private static void readTrack(String[] f) {
        playback = f[6];
        if (f[1].isBlank()) { track = null; status = "Spotify has a session but sent no song title"; return; }
        boolean playing = f[6].equalsIgnoreCase("playing");
        double raw = num(f[4]), dur = num(f[5]);
        long stamp = f.length > 10 ? Long.parseLong(f[10].strip()) : 0;
        shuffle = f.length > 8 && f[8].equalsIgnoreCase("true");
        repeat = f.length > 9 ? (f[9].equals("true") ? "List" : f[9].equals("false") ? "None" : f[9]) : "None";
        lastSeen = System.currentTimeMillis();
        status = "Connected";
        if (f[6].equalsIgnoreCase("stopped") || f[6].equalsIgnoreCase("closed")) { track = null; status = "Spotify is stopped"; return; }
        long wall = System.currentTimeMillis();
        double pos = CLOCK.update(f[1] + "\u0000" + f[2], raw, stamp, playing, dur, wall);
        clockInfo = String.format("Windows said %.1f s, sample age %s", raw, stamp > 0 ? (wall - stamp) / 1000 + " s" : "live");
        Track old = track;
        if (old != null && playing && old.playing && old.title.equals(f[1]) && old.artist.equals(f[2])
                && old.duration == dur && Math.abs(old.now() - pos) < .05) return;
        track = new Track(f[1], f[2], f[3], pos, dur, playing, System.nanoTime());
    }

    private static double num(String s) { return Double.parseDouble(s.replace(',', '.')); }
}
