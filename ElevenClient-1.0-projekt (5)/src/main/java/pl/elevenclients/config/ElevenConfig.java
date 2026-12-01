package pl.elevenclients.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class ElevenConfig {
    /** Skala calego GUI klienta (menu glowne, ekran modow itd.). 1.0 = normalna. */
    public static float guiScale = 0.65f;
    /** Kolor akcentu 0xRRGGBB. */
    public static int accent = 0x0EA5E9;
    /** Wybrane niebo tla menu: 0 = biala zorza, 1 = Glacier, 2 = Dusk. */
    public static int sky = 0;
    /** Przesuniecie grup HUD (lewa, prawa, gorny pasek) w pikselach. */
    /** Przezroczystosc tla HUD 0.2..1. */
    public static float hudOpacity = 0.5f;
    /** Powiadomienia "Wlaczono X!". */
    public static boolean notifications = true;
    /** Wybrana czapka (0 = brak) i jej rozmiar. */
    public static int cosHat = 0;
    public static float hatScale = 1.0f;
    public static int cosCape = 0;
    /** Panel "Nasycenie Kolorow": wartosci sa zapisywane i w pelni interaktywne. Saturacja/Zywosc/Kontrast
     *  NIE zmieniaja jeszcze realnie kolorow swiata (wymaga wlasnego shadera - patrz opis w GUI). */
    public static boolean satEnabled = false;
    public static float satValue = 1.0f, vibValue = 0.5f, contrValue = 1.0f;
    public static boolean satGuiSounds = false;
    public static boolean moduleCounters = true;
    public static boolean hudPulse = false;
    public static int hudLX = 0, hudLY = 0, hudRX = 0, hudRY = 0, hudTX = 0, hudTY = 0;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("elevenclients.properties");
    }

    /** Kazde pole ma wlasny try/catch, zeby jedna uszkodzona linijka w pliku nie kasowala reszty ustawien. */
    private static int getInt(Properties pr, String key, int def) {
        try { return Integer.parseInt(pr.getProperty(key, Integer.toString(def)).trim()); } catch (Exception e) { return def; }
    }
    private static float getFloat(Properties pr, String key, float def) {
        try { return Float.parseFloat(pr.getProperty(key, Float.toString(def)).trim()); } catch (Exception e) { return def; }
    }
    private static boolean getBool(Properties pr, String key, boolean def) {
        String v = pr.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    public static void load() {
        try {
            Path p = file();
            if (!Files.exists(p)) { save(); return; }
            Properties pr = new Properties();
            try (InputStream in = Files.newInputStream(p)) { pr.load(in); }
            guiScale = Math.max(0.3f, Math.min(1.5f, getFloat(pr, "guiScale", 0.65f)));
            try { accent = Integer.parseInt(pr.getProperty("accent", "0EA5E9").trim(), 16); } catch (Exception e) { accent = 0x0EA5E9; }
            sky = Math.max(0, Math.min(2, getInt(pr, "sky", 0)));
            hudOpacity = Math.max(0.2f, Math.min(1f, getFloat(pr, "hudOpacity", 0.5f)));
            notifications = getBool(pr, "notifications", true);
            cosHat = Math.max(0, getInt(pr, "cosHat", 0));
            hatScale = Math.max(0.5f, Math.min(1.5f, getFloat(pr, "hatScale", 1.0f)));
            cosCape = Math.max(0, getInt(pr, "cosCape", 0));
            satEnabled = getBool(pr, "satEnabled", false);
            satValue = Math.max(0f, Math.min(3f, getFloat(pr, "satValue", 1.0f)));
            vibValue = Math.max(0f, Math.min(1f, getFloat(pr, "vibValue", 0.5f)));
            contrValue = Math.max(0f, Math.min(2f, getFloat(pr, "contrValue", 1.0f)));
            satGuiSounds = getBool(pr, "satGuiSounds", false);
            moduleCounters = getBool(pr, "moduleCounters", true);
            hudPulse = getBool(pr, "hudPulse", false);
            hudLX = getInt(pr, "hudLX", 0); hudLY = getInt(pr, "hudLY", 0);
            hudRX = getInt(pr, "hudRX", 0); hudRY = getInt(pr, "hudRY", 0);
            hudTX = getInt(pr, "hudTX", 0); hudTY = getInt(pr, "hudTY", 0);
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            Properties pr = new Properties();
            pr.setProperty("guiScale", Float.toString(guiScale));
            pr.setProperty("accent", String.format("%06X", accent));
            pr.setProperty("sky", Integer.toString(sky));
            pr.setProperty("hudOpacity", Float.toString(hudOpacity));
            pr.setProperty("notifications", Boolean.toString(notifications));
            pr.setProperty("cosHat", Integer.toString(cosHat));
            pr.setProperty("hatScale", Float.toString(hatScale));
            pr.setProperty("cosCape", Integer.toString(cosCape));
            pr.setProperty("satEnabled", Boolean.toString(satEnabled));
            pr.setProperty("satValue", Float.toString(satValue));
            pr.setProperty("vibValue", Float.toString(vibValue));
            pr.setProperty("contrValue", Float.toString(contrValue));
            pr.setProperty("satGuiSounds", Boolean.toString(satGuiSounds));
            pr.setProperty("moduleCounters", Boolean.toString(moduleCounters));
            pr.setProperty("hudPulse", Boolean.toString(hudPulse));
            pr.setProperty("hudLX", Integer.toString(hudLX)); pr.setProperty("hudLY", Integer.toString(hudLY));
            pr.setProperty("hudRX", Integer.toString(hudRX)); pr.setProperty("hudRY", Integer.toString(hudRY));
            pr.setProperty("hudTX", Integer.toString(hudTX)); pr.setProperty("hudTY", Integer.toString(hudTY));
            try (OutputStream out = Files.newOutputStream(file())) { pr.store(out, "ElevenClient"); }
        } catch (Exception ignored) { }
    }
}
