package pl.elevenclients.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import pl.elevenclients.ElevenClients;
import pl.elevenclients.config.ElevenConfig;

/**
 * Peleryny: kilka cienkich, kolorowych "segment\u00f3w" przypietych do pleców gracza (widoczne w F5),
 * ko\u0142ysz\u0105cych si\u0119 na przemian jak materia\u0142 na wietrze (sinusoida z przesuni\u0119ciem fazowym
 * na ka\u017cdy ni\u017cszy segment). Zbudowane na tej samej, sprawdzonej technice co czapki (Hats.java) -
 * renderowanie bloku jako "entity" z MatrixStack, zero nowego ryzykownego API.
 */
public final class Capes {
    public static final String[] NAMES = {
            "Brak", "Czarno-bia\u0142a", "Bia\u0142o-czarna", "Czarno-\u017c\u00f3\u0142ta", "\u017b\u00f3\u0142to-czarna", "Czerwono-czarna"
    };
    /** Kolor podgladu w menu = kolor bazowy peleryny. */
    public static final int[] COLORS = {0x2A2A30, 0x17171C, 0xEDEDF2, 0x17171C, 0xEFCB3E, 0xB22222};
    private static final Block[] BASE = {
            null, Blocks.BLACK_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE
    };
    private static final Block[] ACCENT = {
            null, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE
    };
    private static final int SEGMENTS = 4;

    private Capes() {}

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(Capes::render);
    }

    private static void render(WorldRenderContext ctx) {
        try {
            int id = ElevenConfig.cosCape;
            if (id <= 0 || id >= BASE.length) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            var p = mc.player;
            if (p == null || mc.options.getPerspective().isFirstPerson()) return;
            MatrixStack ms = ctx.matrixStack();
            VertexConsumerProvider vc = ctx.consumers();
            if (ms == null || vc == null) return;

            float td = mc.getRenderTickCounter().getTickDelta(false);
            Vec3d back = p.getLerpedPos(td).subtract(ctx.camera().getPos());
            // kierunek CIALA (nie glowy), zeby peleryna nie krecila sie razem ze spojrzeniem
            float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
            float time = (p.age + td) * 0.1f;
            float width = 0.5f, segH = 0.22f, depth = 0.06f;

            ms.push();
            ms.translate(back.x, back.y + 1.42, back.z);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - bodyYaw));
            ms.translate(0, 0, 0.16); // odsuniecie za plecy
            for (int seg = 0; seg < SEGMENTS; seg++) {
                float sway = (float) Math.sin(time * 1.6 + seg * 0.9) * (3f + seg * 4f);
                ms.push();
                ms.translate(0, -seg * segH, 0);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(8f + sway));
                ms.scale(width, segH, depth);
                ms.translate(-0.5f, -1f, -0.5f);
                mc.getBlockRenderManager().renderBlockAsEntity(BASE[id].getDefaultState(), ms, vc,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
                ms.pop();
            }
            // "logo" - mniejszy, kontrastowy kwadrat na g\u00f3rnym segmencie (jak emblemat na plecach)
            ms.push();
            ms.translate(0, 0.03, -depth * 0.52);
            ms.scale(width * 0.4f, segH * 0.55f, depth * 0.3f);
            ms.translate(-0.5f, -0.9f, -0.5f);
            mc.getBlockRenderManager().renderBlockAsEntity(ACCENT[id].getDefaultState(), ms, vc,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
            ms.pop();
            ms.pop();
        } catch (Throwable t) {
            ElevenClients.LOGGER.warn("Capes: {}", t.toString());
        }
    }
}
