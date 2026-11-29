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
