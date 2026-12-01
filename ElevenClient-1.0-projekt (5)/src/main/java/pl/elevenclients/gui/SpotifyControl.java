package pl.elevenclients.gui;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sterowanie aplikacja Spotify (Windows) bez kluczy API: proste, jednorazowe wywolania PowerShella
 * (bez trzymania otwartego potoku), dzialajace tylko gdy user faktycznie klika przycisk albo co kilka
 * sekund odpytuje tytul okna, wiec nie obciaza gry.
 */
public final class SpotifyControl {
    public static volatile String nowPlaying = "";
    private static volatile String statusMsg = "";
    private static volatile long statusAt;
    public static volatile boolean running;
    private static long last;

    /** Status gasnie sam po kilku sekundach, zamiast wisiec na ekranie w nieskonczonosc. */
    public static String getStatus() {
        return System.currentTimeMillis() - statusAt < 4000 ? statusMsg : "";
    }

    private static void setStatus(String s) { statusMsg = s; statusAt = System.currentTimeMillis(); }

    /** Natychmiastowe wygaszenie komunikatu (np. przy kliknieciu gdzie indziej w oknie). */
    public static void clearStatus() { statusAt = 0; }
    private static final boolean WIN = System.getProperty("os.name", "").toLowerCase().contains("win");

    private SpotifyControl() {}

    public static boolean supported() { return WIN; }

    private static void runAsync(String... cmd) {
        Thread t = new Thread(() -> {
            try { new ProcessBuilder(cmd).start(); } catch (Throwable ignored) { }
        }, "ElevenClient-Spotify-cmd");
        t.setDaemon(true);
        t.start();
    }

    /** Odswieza "co gra" (maks. co 4 s). Jednorazowy proces, czyta wynik asynchronicznie - nic nie laguje. */
    public static void poll() {
        long now = System.currentTimeMillis();
        if (!WIN || now - last < 4000) return;
        last = now;
        Thread t = new Thread(() -> {
            try {
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command",
                        "$p=@(Get-Process Spotify -ErrorAction SilentlyContinue);"
                                + "$t=($p|Where-Object{$_.MainWindowTitle}|Select-Object -First 1 -ExpandProperty MainWindowTitle);"
                                + "[Console]::OutputEncoding=[Text.Encoding]::UTF8; Write-Output ($p.Count.ToString()+'|'+$t)")
                        .redirectErrorStream(true).start();
                String line;
                try (var r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    line = r.readLine();
                }
                if (line == null) return;
                String[] parts = line.split("\\|", 2);
                running = parts.length > 0 && !parts[0].trim().equals("0");
                String title = parts.length > 1 ? parts[1].trim() : "";
                nowPlaying = (title.contains(" - ") && !title.startsWith("Spotify")) ? title : "";
            } catch (Throwable ignored) { }
        }, "ElevenClient-Spotify-poll");
        t.setDaemon(true);
        t.start();
    }

    /** Wysyla prawdziwy klawisz multimedialny Windows (z flaga extended-key, wymagana dla tych VK). */
    private static void mediaKey(int vk) {
        if (!WIN) { setStatus("Sterowanie dzia\u0142a na Windows"); return; }
        String script = "Add-Type -TypeDefinition 'using System;using System.Runtime.InteropServices;"
                + "public class K{[DllImport(\"user32.dll\")]public static extern void keybd_event(byte b,byte s,uint f,UIntPtr e);}';"
                + "[K]::keybd_event(" + vk + ",0,1,[UIntPtr]::Zero);"
                + "Start-Sleep -Milliseconds 30;"
                + "[K]::keybd_event(" + vk + ",0,3,[UIntPtr]::Zero)";
        runAsync("powershell", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", script);
        last = 0; // przy nastepnym renderze odswiez tytul szybciej
    }

    public static void playPause() { mediaKey(179); }
    public static void next() { mediaKey(176); }
    public static void previous() { mediaKey(177); }

    private static void openUri(String uri) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (WIN) runAsync("rundll32", "url.dll,FileProtocolHandler", uri);
        else if (os.contains("mac")) runAsync("open", uri);
        else runAsync("xdg-open", uri);
    }

    /** Uruchamia aplikacje Spotify. */
    public static void openApp() {
        openUri("spotify:");
        setStatus("Uruchamiam Spotify...");
    }

    /** Otwiera wyszukiwanie w aplikacji Spotify - wynik wybierasz i odpalasz juz w Spotify. */
    public static void search(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) { setStatus("Wpisz nazw\u0119 utworu lub wykonawcy"); return; }
        String enc = java.net.URLEncoder.encode(q, StandardCharsets.UTF_8).replace("+", "%20");
        openUri("spotify:search:" + enc);
        setStatus("Szukam w Spotify: " + q);
    }

    /** Odtwarza link ze Spotify (utwor, album, playlista...); zwykly tekst traktuje jako wyszukiwanie. */
    public static void playLink(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (!s.isEmpty() && !s.startsWith("spotify:") && !s.contains("open.spotify.com/")) { search(s); return; }
        String uri = null;
        Matcher m = Pattern.compile("open\\.spotify\\.com/(?:intl-[a-z]+/)?(track|album|playlist|artist|episode|show)/([A-Za-z0-9]+)").matcher(s);
        if (m.find()) uri = "spotify:" + m.group(1) + ":" + m.group(2);
        else if (s.startsWith("spotify:")) uri = s;
        if (uri == null) { setStatus("To nie jest link ze Spotify"); return; }
        if (!uri.endsWith(":play")) uri += ":play";
        openUri(uri);
        setStatus("Wysy\u0142am do Spotify...");
    }
}
