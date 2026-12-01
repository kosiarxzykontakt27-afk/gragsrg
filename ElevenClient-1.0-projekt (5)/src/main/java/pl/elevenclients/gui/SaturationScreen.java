package pl.elevenclients.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import pl.elevenclients.config.ElevenConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel "Nasycenie Kolor\u00f3w" (na wzor znanego z innych klient\u00f3w "Color Saturation"), otwierany
 * wlasnym, prawdziwym klawiszem z Ustawien > Sterowanie (domyslnie G).
 *
 * UCZCIWA UWAGA: suwaki Nasycenie / \u017bywo\u015b\u0107 / Kontrast sa w pelni interaktywne i zapisywane,
 * ale NIE zmieniaja jeszcze realnie kolor\u00f3w swiata - prawdziwe, globalne przebarwienie calej gry
 * (tak jak na nagraniu-wzorze) wymaga wlasnego shadera (GLSL post-process), co jest osobnym,
 * znacznie wiekszym zadaniem. Suwak Jasno\u015b\u0107 JEST prawdziwy - steruje tym samym ustawieniem
 * gamma co w zwyklych Ustawieniach gry.
 */
public class SaturationScreen extends Screen {
    private static final int WW = 300, WH = 330;

    private static class Hit { int x1, y1, x2, y2; Runnable run; }

    private final Screen parent;
    private final KeyBinding bind;
    private final List<Hit> hits = new ArrayList<>();
    private float s, wx, wy;
    private boolean dragSat, dragVib, dragContr, dragBright;

    public SaturationScreen(Screen parent, KeyBinding bind) {
        super(Text.literal("Nasycenie Kolor\u00f3w"));
        this.parent = parent;
        this.bind = bind;
    }

    private int accent() { return 0xFF000000 | ElevenConfig.accent; }

    private void hit(int x1, int y1, int x2, int y2, Runnable r) {
        Hit h = new Hit(); h.x1 = x1; h.y1 = y1; h.x2 = x2; h.y2 = y2; h.run = r; hits.add(h);
    }

    private void layout() {
        s = Math.min(ElevenConfig.guiScale * 1.15f, Math.min((width - 20f) / WW, (height - 20f) / WH));
        wx = (width - WW * s) / 2f;
        wy = (height - WH * s) / 2f;
    }

    private void slider(DrawContext c, double lmx, double lmy, int y, String label, float value, float min, float max, String fmt, boolean dragging) {
        Draw.text(c, textRenderer, label, 18, y, 0xFFA2A2AE, 0.85f);
        String val = String.format(fmt, value);
        Draw.text(c, textRenderer, val, WW - 18 - Draw.width(textRenderer, val, 0.85f), y, 0xFFF4F4F8, 0.85f);
        int ty = y + 13, tx1 = 18, tx2 = WW - 18;
        c.fill(tx1, ty, tx2, ty + 3, 0xFF2C2C34);
        float pct = (value - min) / (max - min);
        int knob = tx1 + Math.round(pct * (tx2 - tx1));
        c.fill(tx1, ty, knob, ty + 3, accent());
        boolean hov = lmx >= tx1 - 4 && lmx <= tx2 + 4 && lmy >= ty - 6 && lmy <= ty + 9;
        Draw.round(c, knob - 4, ty - 4, knob + 4, ty + 7, 4, (hov || dragging) ? 0xFFFFFFFF : accent());
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        layout();
        hits.clear();
        c.fill(0, 0, width, height, 0xAA000000);
        double lmx = (mx - wx) / s, lmy = (my - wy) / s;
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(wx, wy, 0);
        m.scale(s, s, 1f);

        Draw.roundBorder(c, 0, 0, WW, WH, 10, 0xF20A0A0E, 0xFF26262D);
        Draw.text(c, textRenderer, "Nasycenie Kolor\u00f3w", 16, 12, 0xFFF4F4F8, 1.3f);
        Draw.text(c, textRenderer, "v1.0", 16 + Draw.width(textRenderer, "Nasycenie Kolor\u00f3w", 1.3f) + 6, 15, 0xFF62626E, 0.8f);
        boolean hovX = lmx >= WW - 24 && lmx <= WW - 10 && lmy >= 10 && lmy <= 24;
        Draw.text(c, textRenderer, "\u2715", WW - 20, 12, hovX ? 0xFFFFFFFF : 0xFF8E8E9A, 1.1f);
        hit(WW - 24, 8, WW - 8, 26, this::close);
        Draw.text(c, textRenderer, "\u017bywe nasycenie \u015bwiata i ulepszenie wizualne", 16, 30, 0xFF62626E, 0.8f);

        // --- Sekcja: Nasycenie ---
        Draw.roundBorder(c, 10, 44, WW - 10, 196, 8, 0xFF14141A, 0xFF26262D);
        Draw.text(c, textRenderer, "Nasycenie", 18, 50, 0xFFF4F4F8, 1.0f);
        boolean en = ElevenConfig.satEnabled;
        Draw.text(c, textRenderer, "W\u0142\u0105cz nasycenie", 18, 66, 0xFFA2A2AE, 0.85f);
        int tgX = WW - 18 - 32;
        Draw.round(c, tgX, 62, tgX + 32, 76, 7, en ? accent() : 0xFF2C2C34);
        int tgK = tgX + 2 + (en ? 16 : 0);
        Draw.round(c, tgK, 64, tgK + 12, 74, 6, 0xFFFFFFFF);
        hit(tgX - 4, 60, tgX + 36, 78, () -> { ElevenConfig.satEnabled = !ElevenConfig.satEnabled; ElevenConfig.save(); });

        slider(c, lmx, lmy, 88, "Nasycenie", ElevenConfig.satValue, 0f, 3f, "%.2f", dragSat);
        slider(c, lmx, lmy, 112, "\u017bywo\u015b\u0107", ElevenConfig.vibValue, 0f, 1f, "%.2f", dragVib);
        slider(c, lmx, lmy, 136, "Kontrast", ElevenConfig.contrValue, 0f, 2f, "%.2f", dragContr);
        float gamma = (float) MinecraftClient.getInstance().options.getGamma().getValue();
        slider(c, lmx, lmy, 160, "Jasno\u015b\u0107", gamma, 0f, 1f, "%.2f", dragBright);
        Draw.text(c, textRenderer, "Nasycenie / \u017bywo\u015b\u0107 / Kontrast wymagaj\u0105 shadera - na razie tylko zapisuj\u0105 si\u0119.",
                18, 182, 0xFF62626E, 0.65f);

        // --- Sekcja: Interfejs ---
        Draw.roundBorder(c, 10, 202, WW - 10, WH - 10, 8, 0xFF14141A, 0xFF26262D);
        Draw.text(c, textRenderer, "Interfejs", 18, 208, 0xFFF4F4F8, 1.0f);

        Draw.text(c, textRenderer, "Klawisz menu", 18, 226, 0xFFA2A2AE, 0.85f);
        String keyName = bind.getBoundKeyLocalizedText().getString();
        int kbx2 = WW - 18, kbx1 = kbx2 - 90;
        boolean hovK = lmx >= kbx1 && lmx <= kbx2 && lmy >= 222 && lmy <= 236;
        Draw.roundBorder(c, kbx1, 222, kbx2, 236, 6, hovK ? 0xFF1E1E25 : 0xFF0E0E12, hovK ? accent() : 0xFF34343D);
        Draw.textC(c, textRenderer, keyName, (kbx1 + kbx2) / 2f, 225, 0xFFF4F4F8, 0.8f);
        hit(kbx1, 222, kbx2, 236, () -> status = "Zmie\u0144 w: Ustawienia > Sterowanie > ElevenClient");

        Draw.text(c, textRenderer, "Motyw GUI", 18, 246, 0xFFA2A2AE, 0.85f);
        int[] palette = {0xFFFFFFFF, 0xFF8B5CF6, 0xFF3B82F6, 0xFF22C55E, 0xFFF97316, 0xFFEC4899, 0xFFEF4444, 0xFFEFCB3E};
        int px = 18;
        for (int col : palette) {
            boolean sel = (col & 0xFFFFFF) == ElevenConfig.accent, hov = lmx >= px && lmx <= px + 16 && lmy >= 256 && lmy <= 272;
            if (sel || hov) Draw.round(c, px - 2, 254, px + 18, 274, 5, sel ? 0xFFFFFFFF : 0x99FFFFFF);
            Draw.round(c, px, 256, px + 16, 272, 4, col);
            final int cc = col & 0xFFFFFF;
            hit(px, 256, px + 16, 272, () -> { ElevenConfig.accent = cc; ElevenConfig.save(); });
            px += 24;
        }

        Draw.text(c, textRenderer, "D\u017awi\u0119ki GUI", 18, 288, 0xFFA2A2AE, 0.85f);
        boolean snd = ElevenConfig.satGuiSounds;
        int sX = WW - 18 - 32;
        Draw.round(c, sX, 284, sX + 32, 298, 7, snd ? accent() : 0xFF2C2C34);
        int sK = sX + 2 + (snd ? 16 : 0);
        Draw.round(c, sK, 286, sK + 12, 296, 6, 0xFFFFFFFF);
        hit(sX - 4, 282, sX + 36, 300, () -> { ElevenConfig.satGuiSounds = !ElevenConfig.satGuiSounds; ElevenConfig.save(); });

        if (status != null) Draw.text(c, textRenderer, status, 18, WH - 16, 0xFFA2A2AE, 0.7f);
        m.pop();
    }

    private String status;

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        double lmx = (mx - wx) / s, lmy = (my - wy) / s;
        if (lmy >= 101 && lmy <= 116) { dragSat = true; dragSliderTo(lmx, 0, 3, v -> { ElevenConfig.satValue = v; }); return true; }
        if (lmy >= 125 && lmy <= 140) { dragVib = true; dragSliderTo(lmx, 0, 1, v -> { ElevenConfig.vibValue = v; }); return true; }
        if (lmy >= 149 && lmy <= 164) { dragContr = true; dragSliderTo(lmx, 0, 2, v -> { ElevenConfig.contrValue = v; }); return true; }
        if (lmy >= 173 && lmy <= 188) { dragBright = true; dragSliderTo(lmx, 0, 1, v -> MinecraftClient.getInstance().options.getGamma().setValue((double) v)); return true; }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (lmx >= h.x1 && lmx < h.x2 && lmy >= h.y1 && lmy < h.y2) { h.run.run(); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void dragSliderTo(double lmx, float min, float max, java.util.function.Consumer<Float> apply) {
        float pct = (float) Math.max(0, Math.min(1, (lmx - 18) / (double) (WW - 36)));
        apply.accept(min + pct * (max - min));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button != 0 || (!dragSat && !dragVib && !dragContr && !dragBright)) return super.mouseDragged(mx, my, button, dx, dy);
        double lmx = (mx - wx) / s;
        if (dragSat) dragSliderTo(lmx, 0, 3, v -> ElevenConfig.satValue = v);
        if (dragVib) dragSliderTo(lmx, 0, 1, v -> ElevenConfig.vibValue = v);
        if (dragContr) dragSliderTo(lmx, 0, 2, v -> ElevenConfig.contrValue = v);
        if (dragBright) dragSliderTo(lmx, 0, 1, v -> MinecraftClient.getInstance().options.getGamma().setValue((double) v));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragSat || dragVib || dragContr || dragBright) { dragSat = dragVib = dragContr = dragBright = false; ElevenConfig.save(); return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void close() {
        ElevenConfig.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
