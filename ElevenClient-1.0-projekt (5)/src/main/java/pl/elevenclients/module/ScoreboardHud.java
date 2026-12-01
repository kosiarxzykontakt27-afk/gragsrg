package pl.elevenclients.module;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import pl.elevenclients.config.ElevenConfig;
import pl.elevenclients.gui.Draw;

import java.util.ArrayList;
import java.util.List;

/**
 * Wlasny wyglad tablicy wynikow (sidebar) zamiast szarego paska Minecrafta - te same dane,
 * ktore serwer i tak wysyla kazdemu graczowi (klan, kasa, zabojstwa itp. - w zaleznosci od serwera),
 * tylko w stylu reszty HUD-u. Gdy modul jest wlaczony, oryginalny pasek jest ukrywany (patrz mixin).
 */
public class ScoreboardHud extends Module {
    public ScoreboardHud() {
        super("visual", "HUD", "Custom Scoreboard", "W\u0142asny wygl\u0105d tablicy wynik\u00f3w serwera");
    }

    @Override
    public void onRender(DrawContext c) {
        if (mc.player == null || mc.world == null) return;
        Scoreboard sb = mc.world.getScoreboard();
        ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (obj == null) return;

        List<ScoreboardEntry> entries = new ArrayList<>(sb.getScoreboardEntries(obj));
        // sortowanie malejace: najwyzszy wynik pierwszy (tak jak wanilijny sidebar)
        entries.sort((a, b) -> a.value() != b.value() ? Integer.compare(b.value(), a.value())
                : a.owner().compareToIgnoreCase(b.owner()));
        // bierzemy TOP 15 (najwyzsze wyniki), a nie 15 ostatnich z posortowanej listy -
        // wczesniejsza wersja brala przez pomylke 15 NAJGORSZYCH wpisow przy dluzszej tablicy
        if (entries.size() > 15) entries = entries.subList(0, 15);

        String title = obj.getDisplayName().getString();
        int accent = 0xFF000000 | ElevenConfig.accent;
        int bg = (int) (ElevenConfig.hudOpacity * 255f) << 24;

        int rowH = 13, pad = 8, minW = 160, maxW = 220;
        var tr = mc.textRenderer;
        int w = Math.min(maxW, Math.max(minW, tr.getWidth(title) + pad * 2 + 6));
        List<String> lines = new ArrayList<>(entries.size());
        int usableTextW = maxW - pad * 2;
        for (ScoreboardEntry e : entries) {
            String full = e.display() != null ? e.display().getString() : e.owner() + ": " + e.value();
            String line = full;
            // obcinamy zbyt dlugie linie, zeby panel nigdy nie urosl ponad maxW i nie zaslonil ekranu
            if (tr.getWidth(line) > usableTextW) {
                while (line.length() > 1 && tr.getWidth(line + "...") > usableTextW) line = line.substring(0, line.length() - 1);
                line = line + "...";
            }
            lines.add(line);
            w = Math.min(maxW, Math.max(w, tr.getWidth(line) + pad * 2));
        }
        int h = 22 + lines.size() * rowH + 6;
        int x2 = c.getScaledWindowWidth() - 6, x1 = x2 - w;
        int y1 = 6, y2 = y1 + h;

        Draw.roundBorder(c, x1, y1, x2, y2, 8, bg | 0x101418, Draw.fade(accent, 0.45f));
        Draw.round(c, x1, y1, x2, y1 + 18, 8, accent);
        c.fill(x1, y1 + 12, x2, y1 + 18, accent);
        Draw.textC(c, tr, title, (x1 + x2) / 2f, y1 + 5, 0xFFFFFFFF, 0.95f);

        int ry = y1 + 24;
        for (String line : lines) {
            c.drawText(tr, line, x1 + pad, ry, 0xFFE8E8EE, false);
            ry += rowH;
        }
    }
}
