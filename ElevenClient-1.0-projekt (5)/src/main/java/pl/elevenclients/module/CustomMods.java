package pl.elevenclients.module;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Piec autorskich modulow dodanych na prosbe uzytkownika: EasyCraft, Quick Chat, Death Coords,
 * Pickup Log i Combo Counter. Kazdy jest celowo zbudowany tylko na stabilnych, prostych API
 * (ItemStack/PlayerInventory/crosshairTarget), bez ryzykownych wnetrznosci systemu craftingu.
 */
public final class CustomMods {
    private CustomMods() {}

    /** Pojedynczy skladnik: przedmiot + wymagana ilosc. */
    private record Ingr(Item item, int count) {}

    /** Przepis: nazwa wynikowa + lista skladnikow. */
    private record Dish(String name, Ingr... need) {
        boolean craftable(java.util.function.ToIntFunction<Item> owned) {
            for (Ingr i : need) if (owned.applyAsInt(i.item()) < i.count()) return false;
            return true;
        }
    }

    private static final Dish[] RECIPES = {
            new Dish("Sto\u0142 rzemie\u015blniczy", new Ingr(Items.OAK_PLANKS, 4)),
            new Dish("Piec", new Ingr(Items.COBBLESTONE, 8)),
            new Dish("Skrzynia", new Ingr(Items.OAK_PLANKS, 8)),
            new Dish("Pochodnia", new Ingr(Items.COAL, 1), new Ingr(Items.STICK, 1)),
            new Dish("Kilof drewniany", new Ingr(Items.OAK_PLANKS, 3), new Ingr(Items.STICK, 2)),
            new Dish("Kilof kamienny", new Ingr(Items.COBBLESTONE, 3), new Ingr(Items.STICK, 2)),
            new Dish("Kilof \u017celazny", new Ingr(Items.IRON_INGOT, 3), new Ingr(Items.STICK, 2)),
            new Dish("Kilof diamentowy", new Ingr(Items.DIAMOND, 3), new Ingr(Items.STICK, 2)),
            new Dish("Miecz drewniany", new Ingr(Items.OAK_PLANKS, 2), new Ingr(Items.STICK, 1)),
            new Dish("Miecz kamienny", new Ingr(Items.COBBLESTONE, 2), new Ingr(Items.STICK, 1)),
            new Dish("Miecz \u017celazny", new Ingr(Items.IRON_INGOT, 2), new Ingr(Items.STICK, 1)),
            new Dish("Miecz diamentowy", new Ingr(Items.DIAMOND, 2), new Ingr(Items.STICK, 1)),
            new Dish("Siekiera \u017celazna", new Ingr(Items.IRON_INGOT, 3), new Ingr(Items.STICK, 2)),
            new Dish("\u0141opata \u017celazna", new Ingr(Items.IRON_INGOT, 1), new Ingr(Items.STICK, 2)),
            new Dish("Wiadro", new Ingr(Items.IRON_INGOT, 3)),
            new Dish("Tarcza", new Ingr(Items.OAK_PLANKS, 6), new Ingr(Items.IRON_INGOT, 1)),
            new Dish("\u0141uk", new Ingr(Items.STICK, 3), new Ingr(Items.STRING, 3)),
            new Dish("W\u0119dka", new Ingr(Items.STICK, 3), new Ingr(Items.STRING, 2)),
            new Dish("Kompas", new Ingr(Items.IRON_INGOT, 4), new Ingr(Items.REDSTONE, 1)),
            new Dish("Zegar", new Ingr(Items.GOLD_INGOT, 4), new Ingr(Items.REDSTONE, 1)),
            new Dish("Drabina", new Ingr(Items.STICK, 7)),
            new Dish("Papier", new Ingr(Items.SUGAR_CANE, 3)),
            new Dish("Chleb", new Ingr(Items.WHEAT, 3)),
            new Dish("\u0141\u00f3\u017cko", new Ingr(Items.WHITE_WOOL, 3), new Ingr(Items.OAK_PLANKS, 3)),
            new Dish("Blok \u017celaza", new Ingr(Items.IRON_INGOT, 9)),
            new Dish("Kowad\u0142o", new Ingr(Items.IRON_BLOCK, 3), new Ingr(Items.IRON_INGOT, 4)),
    };

    public static class EasyCraft extends Module {
        public EasyCraft() { super("visual", "HUD", "EasyCraft", "Pokazuje popularne przepisy, kt\u00f3re mo\u017cesz teraz zrobi\u0107"); }

        @Override public void onRender(DrawContext c) {
            var p = mc.player;
            if (p == null) return;
            java.util.function.ToIntFunction<Item> owned = item -> {
                int total = 0;
                for (ItemStack s : p.getInventory().main) if (s.getItem() == item) total += s.getCount();
                return total;
            };
            List<String> ready = new ArrayList<>();
            for (Dish d : RECIPES) if (d.craftable(owned)) ready.add(d.name());
            if (ready.isEmpty()) { Hud.left(c, "EasyCraft: brak materia\u0142\u00f3w"); return; }
            Hud.left(c, "EasyCraft - mo\u017cesz zrobi\u0107:");
            int max = Math.min(8, ready.size());
            for (int i = 0; i < max; i++) Hud.left(c, "\u2022 " + ready.get(i));
            if (ready.size() > max) Hud.left(c, "... i " + (ready.size() - max) + " wi\u0119cej");
        }
    }

    public static class QuickChat extends Module {
        private static final String[] MSGS = {"gg", "dzi\u0119ki!", "jeden moment", "nara!", "gl hf"};
        private static final int[] KEYS = {GLFW.GLFW_KEY_KP_1, GLFW.GLFW_KEY_KP_2, GLFW.GLFW_KEY_KP_3, GLFW.GLFW_KEY_KP_4, GLFW.GLFW_KEY_KP_5};
        private final boolean[] held = new boolean[KEYS.length];

        public QuickChat() { super("mods", "Player", "Quick Chat", "Numpad 1-5 wysy\u0142a gotowe wiadomo\u015bci na czat"); }

        @Override public void onTick() {
            var p = mc.player;
            var nh = mc.getNetworkHandler();
            if (p == null || nh == null) return;
            long h = mc.getWindow().getHandle();
            for (int i = 0; i < KEYS.length; i++) {
                boolean down = mc.currentScreen == null && GLFW.glfwGetKey(h, KEYS[i]) == GLFW.GLFW_PRESS;
                if (down && !held[i]) nh.sendChatMessage(MSGS[i]);
                held[i] = down;
            }
        }
    }

    public static class DeathCoords extends Module {
        private static String lastInfo = "";
        /** Udostepnione tez modulowi EasyNav - wspolrzedne ostatniej smierci (null, dopoki nie umrzesz). */
        private static volatile double[] lastPos = null;
        private static volatile String lastDim = "";

        public DeathCoords() { super("visual", "HUD", "Death Coords", "Pami\u0119ta miejsce ostatniej \u015bmierci w tej sesji"); }

        @Override public void onTick() {
            var p = mc.player;
            if (p != null && p.isDead() && mc.world != null) {
                lastPos = new double[]{p.getX(), p.getY(), p.getZ()};
                lastDim = mc.world.getRegistryKey().getValue().getPath();
                lastInfo = Math.round(p.getX()) + ", " + Math.round(p.getY()) + ", " + Math.round(p.getZ())
                        + "  (" + lastDim + ")";
            }
        }

        @Override public void onRender(DrawContext c) {
            if (lastInfo.isEmpty()) { Hud.left(c, "Death Coords: jeszcze nie umar\u0142e\u015b"); return; }
            Hud.left(c, "Ostatnia \u015bmier\u0107: " + lastInfo);
        }
    }

    /** Strzalka + dystans do miejsca ostatniej smierci (buduje na danych z Death Coords). */
    public static class EasyNav extends Module {
        public EasyNav() { super("visual", "HUD", "EasyNav", "Kierunek i dystans do miejsca ostatniej \u015bmierci"); }

        @Override public void onRender(DrawContext c) {
            var p = mc.player;
            double[] target = DeathCoords.lastPos;
            if (p == null || mc.world == null || target == null) { Hud.right(c, "EasyNav: brak zapisanej \u015bmierci"); return; }
            String curDim = mc.world.getRegistryKey().getValue().getPath();
            if (!curDim.equals(DeathCoords.lastDim)) { Hud.right(c, "EasyNav: to inny wymiar (" + DeathCoords.lastDim + ")"); return; }

            double dx = target[0] - p.getX(), dz = target[2] - p.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            double rel = bearing - p.getYaw();
            while (rel < -180) rel += 360;
            while (rel > 180) rel -= 360;
            String[] names = {"\u2191 przed Tob\u0105", "\u2197 z przodu-prawo", "\u2192 w prawo", "\u2198 z ty\u0142u-prawo",
                    "\u2193 za Tob\u0105", "\u2199 z ty\u0142u-lewo", "\u2190 w lewo", "\u2196 z przodu-lewo"};
            int idx = (int) Math.round(rel / 45.0) & 7;
            Hud.right(c, "EasyNav: " + names[idx] + "  " + Math.round(dist) + "m");
        }
    }

    public static class PickupLog extends Module {
        private record Entry(String text, long time) {}
        private final ArrayDeque<Entry> log = new ArrayDeque<>();
        private ItemStack[] prevMain = new ItemStack[0];

        public PickupLog() { super("visual", "HUD", "Pickup Log", "Krótka lista ostatnio podniesionych przedmiot\u00f3w"); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null) return;
            var main = p.getInventory().main;
            if (prevMain.length != main.size()) prevMain = new ItemStack[main.size()];
            for (int i = 0; i < main.size(); i++) {
                ItemStack now = main.get(i), before = prevMain[i];
                int nowC = now == null ? 0 : now.getCount();
                int beforeC = before == null ? 0 : before.getCount();
                boolean sameItem = before != null && now != null && before.getItem() == now.getItem();
                if (nowC > beforeC) {
                    int gained = sameItem ? nowC - beforeC : nowC;
                    if (!now.isEmpty() && gained > 0) {
                        log.addLast(new Entry("+" + gained + " " + now.getName().getString(), Util.getMeasuringTimeMs()));
                        if (log.size() > 6) log.pollFirst();
                    }
                }
                prevMain[i] = now == null ? ItemStack.EMPTY : now.copy();
            }
        }

        @Override public void onRender(DrawContext c) {
            long now = Util.getMeasuringTimeMs();
            while (!log.isEmpty() && now - log.peekFirst().time() > 8000) log.pollFirst();
            if (log.isEmpty()) return;
            Hud.left(c, "Pickup Log:");
            for (Entry e : log) Hud.left(c, e.text());
        }
    }

    /**
     * Trzymajac shift, odpychasz wlasnym hitboxem graczy stojacych tuz obok Ciebie.
     * UWAGA: naprawde "czuc" to beda tylko boty/inni gracze symulowani lokalnie (np. w singlu) -
     * na prawdziwym serwerze multiplayer pozycje innych graczy sa ustalane przez serwer, wiec taki
     * lokalny "pchniecie" zwykle zostanie juz w nastepnej klatce nadpisane przez pakiet z serwera.
     */
    public static class EasyPunch extends Module {
        public EasyPunch() { super("mods", "Combat", "EasyPunch", "Shift odpycha graczy stoj\u0105cych obok Ciebie"); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null || mc.world == null || !p.isSneaking()) return;
            double reach = 2.0;
            for (var e : mc.world.getEntities()) {
                if (!(e instanceof net.minecraft.entity.player.PlayerEntity pe) || pe == p) continue;
                double dx = pe.getX() - p.getX(), dz = pe.getZ() - p.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > reach || dist < 0.01) continue;
                double nx = dx / dist, nz = dz / dist;
                double power = 0.55 * (1 - dist / reach) + 0.15;
                pe.addVelocity(nx * power, 0.18, nz * power);
                pe.velocityModified = true;
            }
        }
    }

    /** Siatka ikon z liczbami (styl "Zapasy"/"Inventory HUD" znany z innych klientow) zamiast samego tekstu. */
    public static class Zapasy extends Module {
        private static final Item[] ITEMS = {
                Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
                Items.END_CRYSTAL, Items.WATER_BUCKET, Items.LAVA_BUCKET, Items.OBSIDIAN,
                Items.COBWEB, Items.ARROW, Items.GOLDEN_CARROT, Items.EXPERIENCE_BOTTLE
        };

        public Zapasy() { super("visual", "HUD", "Zapasy", "Siatka ikon z liczb\u0105 posiadanych kluczowych przedmiot\u00f3w"); }

        @Override public void onRender(DrawContext c) {
            var p = mc.player;
            if (p == null) return;
            java.util.function.ToIntFunction<Item> owned = item -> {
                int total = 0;
                for (ItemStack s : p.getInventory().main) if (s.getItem() == item) total += s.getCount();
                return total;
            };
            int cols = 4, cell = 22, pad = 8;
            List<Item> have = new ArrayList<>();
            for (Item it : ITEMS) if (owned.applyAsInt(it) > 0) have.add(it);
            if (have.isEmpty()) return;
            int rows = (have.size() + cols - 1) / cols;
            int w = cols * cell + pad * 2, h = rows * cell + pad * 2 + 16;
            int x2 = c.getScaledWindowWidth() - 6, x1 = x2 - w;
            int y1 = c.getScaledWindowHeight() / 2 - h / 2, y2 = y1 + h;
            int accent = 0xFF000000 | pl.elevenclients.config.ElevenConfig.accent;
            int bg = (int) (pl.elevenclients.config.ElevenConfig.hudOpacity * 255f) << 24;

            Draw.roundBorder(c, x1, y1, x2, y2, 8, bg | 0x101418, Draw.fade(accent, 0.45f));
            Draw.round(c, x1, y1, x2, y1 + 16, 8, accent);
            c.fill(x1, y1 + 10, x2, y1 + 16, accent);
            Draw.textC(c, mc.textRenderer, "Zapasy", (x1 + x2) / 2f, y1 + 4, 0xFFFFFFFF, 0.9f);

            for (int i = 0; i < have.size(); i++) {
                int cx = x1 + pad + (i % cols) * cell, cy = y1 + 18 + pad + (i / cols) * cell;
                ItemStack st = new ItemStack(have.get(i), owned.applyAsInt(have.get(i)));
                Draw.round(c, cx - 2, cy - 2, cx + 18, cy + 18, 4, 0x66000000);
                c.drawItem(st, cx, cy);
                c.drawStackOverlay(mc.textRenderer, st, cx, cy);
            }
        }
    }

    /** Zapisuje "baze" (dom) pod jednym klawiszem - trwa do konca sesji gry (jak Death Coords). */
    public static class EasyBaza extends Module {
        private static double[] pos = null;
        private static String dim = "";
        private boolean held;

        public EasyBaza() { super("mods", "Player", "EasyBaza", "Numpad 0 zapisuje \"baz\u0119\"; panel pokazuje kierunek i dystans"); }

        @Override public void onTick() {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            long h = mc.getWindow().getHandle();
            boolean down = mc.currentScreen == null && GLFW.glfwGetKey(h, GLFW.GLFW_KEY_KP_0) == GLFW.GLFW_PRESS;
            if (down && !held) {
                pos = new double[]{p.getX(), p.getY(), p.getZ()};
                dim = mc.world.getRegistryKey().getValue().getPath();
            }
            held = down;
        }

        @Override public void onRender(DrawContext c) {
            var p = mc.player;
            if (p == null || mc.world == null) return;
            if (pos == null) { Hud.left(c, "EasyBaza: Numpad 0, \u017ceby zapisa\u0107"); return; }
            String curDim = mc.world.getRegistryKey().getValue().getPath();
            if (!curDim.equals(dim)) { Hud.left(c, "EasyBaza: inny wymiar (" + dim + ")"); return; }
            double dx = pos[0] - p.getX(), dz = pos[2] - p.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            String dir = bearingWord(dx, dz, p.getYaw());
            Hud.left(c, "EasyBaza: " + dir + "  " + Math.round(dist) + "m");
        }
    }

    /** Wspolna "kompasowa" etykieta kierunku wzgledem patrzenia gracza - uzywane przez EasyNav/EasyBaza. */
    private static String bearingWord(double dx, double dz, float yaw) {
        double bearing = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = bearing - yaw;
        while (rel < -180) rel += 360;
        while (rel > 180) rel -= 360;
        String[] names = {"\u2191 przed Tob\u0105", "\u2197 z przodu-prawo", "\u2192 w prawo", "\u2198 z ty\u0142u-prawo",
                "\u2193 za Tob\u0105", "\u2199 z ty\u0142u-lewo", "\u2190 w lewo", "\u2196 z przodu-lewo"};
        int idx = (int) Math.round(rel / 45.0) & 7;
        return names[idx];
    }

    /** Statyczna karta pomocy - lista wlasnych skrotow klawiszowych moda (sama nie wplywa na rozgrywke). */
    public static class EasyKeybinds extends Module {
        public EasyKeybinds() { super("visual", "HUD", "EasyKeybinds", "Przypomnienie w\u0142asnych skr\u00f3t\u00f3w klawiszowych moda"); }

        @Override public void onRender(DrawContext c) {
            Hud.left(c, "Skr\u00f3ty ElevenClient:");
            Hud.left(c, "Right Shift - menu modow");
            Hud.left(c, "; - Kontrola graczy");
            Hud.left(c, "O - Spotify");
            Hud.left(c, "Numpad 1-5 - Quick Chat");
            Hud.left(c, "Numpad 0 - zapisz Baz\u0119 (EasyBaza)");
        }
    }

    /** Automatycznie wysyla "gg" na czat w momencie smierci (raz na zgon, nie spamuje co klatke). */
    public static class EasyGG extends Module {
        private boolean wasDead;

        public EasyGG() { super("mods", "Player", "EasyGG", "Automatyczne \"gg\" na czacie po \u015bmierci"); }

        @Override public void onEnable() { wasDead = false; }

        @Override public void onTick() {
            var p = mc.player;
            var nh = mc.getNetworkHandler();
            if (p == null || nh == null) { wasDead = false; return; }
            boolean dead = p.isDead();
            if (dead && !wasDead) nh.sendChatMessage("gg");
            wasDead = dead;
        }
    }

    public static class ComboCounter extends Module {
        private int combo = 0;
        private long lastHit = 0;
        private int bestCombo = 0;
        private boolean lp;

        public ComboCounter() { super("mods", "Combat", "Combo Counter", "Licznik trafie\u0144 pod rz\u0105d w tego samego przeciwnika"); }

        @Override public void onTick() {
            long h = mc.getWindow().getHandle();
            boolean down = mc.currentScreen == null && GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            long now = Util.getMeasuringTimeMs();
            if (down && !lp && mc.crosshairTarget instanceof EntityHitResult ehr
                    && ehr.getEntity() instanceof LivingEntity && ehr.getEntity().getType() != EntityType.ARMOR_STAND) {
                combo++;
                bestCombo = Math.max(bestCombo, combo);
                lastHit = now;
            }
            lp = down;
            if (combo > 0 && now - lastHit > 1500) combo = 0;
        }

        @Override public void onRender(DrawContext c) {
            if (combo <= 1) { Hud.right(c, "Combo: rekord " + bestCombo); return; }
            Hud.right(c, "Combo x" + combo + " (rekord " + bestCombo + ")");
        }
    }
}
