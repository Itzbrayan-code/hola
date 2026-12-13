package com.legendaryssj.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Cinemática de transformación (150 ticks = 7.5 s):
 *   0-60   carga: zoom hacia dentro, temblor creciente, viñeta verde, rayos de energía, latidos
 *   60     FLASH blanco + golpe de FOV (el "drop")
 *   60-90  temblor fuerte + zoom explosivo
 *   66-140 título con efecto "slam"
 *   0-15 / 135-150  barras de cine entrando/saliendo
 */
public final class CutsceneClient {
    public static final int DURATION = 150;

    private static int tick = -1;
    private static Perspective previousPerspective;

    private CutsceneClient() {}

    public static boolean active() {
        return tick >= 0;
    }

    public static void start(MinecraftClient mc) {
        tick = 0;
        previousPerspective = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); // vemos la transformación de frente
    }

    public static void end(MinecraftClient mc) {
        if (tick < 0) return;
        tick = -1;
        if (previousPerspective != null) {
            mc.options.setPerspective(previousPerspective);
            previousPerspective = null;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (tick < 0) return;
        tick++;
        if (tick > DURATION) end(mc);
    }

    // ------------------------------------------------------------ helpers

    private static float smooth(float x) {
        if (x <= 0) return 0;
        if (x >= 1) return 1;
        return x * x * (3 - 2 * x);
    }

    private static float clamp01(float x) {
        return x < 0 ? 0 : Math.min(x, 1);
    }

    private static int argb(int a, int r, int g, int b) {
        a = Math.max(0, Math.min(255, a));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------ usados por los mixins

    /** Grados que se suman al FOV. */
    public static float fovOffset(float delta) {
        if (tick < 0) return 0;
        float t = tick + delta;
        float v = 0;
        if (t < 60) {
            v -= 14f * smooth(t / 60f);                                 // zoom hacia dentro
            v += 3f * Math.max(0f, 1f - ((t % 20f) / 5f));              // pulso de latido
        } else if (t < 90) {
            float k = 1f - (t - 60f) / 30f;
            v += 40f * k * k;                                           // golpe explosivo
        }
        return v;
    }

    /** Amplitud del temblor de cámara en grados. */
    public static float shake(float delta) {
        if (tick < 0) return 0;
        float t = tick + delta;
        if (t < 60) return 1.0f * smooth(t / 60f);
        if (t < 80) return 3.5f * (1f - (t - 60f) / 20f) + 0.6f;
        if (t < 130) return 0.6f * (1f - (t - 80f) / 50f);
        return 0;
    }

    // ------------------------------------------------------------ HUD / "edit"

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        if (tick < 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float t = tick + counter.getTickDelta(true);
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        // --- tinte verde que respira
        float tint = t < 60 ? smooth(t / 60f) : Math.max(0f, 1f - (t - 60f) / 70f);
        float flicker = 0.75f + 0.25f * (float) Math.sin(t * 1.7);
        ctx.fill(0, 0, w, h, argb((int) (55 * tint * flicker), 20, 255, 40));

        // --- viñeta oscura-verde (marcos concéntricos)
        float vig = t < 60 ? 170f * smooth(t / 60f) : Math.max(40f, 170f * (1f - (t - 60f) / 40f));
        int steps = 30;
        for (int i = 0; i < steps; i++) {
            float f = 1f - i / (float) steps;
            int c = argb((int) (vig * f * f), 0, 25, 0);
            ctx.fill(0, i, w, i + 1, c);
            ctx.fill(0, h - i - 1, w, h - i, c);
            ctx.fill(i, 0, i + 1, h, c);
            ctx.fill(w - i - 1, 0, w - i, h, c);
        }

        // --- rayos de energía ascendentes (estelas verticales)
        if (t > 8 && t < 125) {
            boolean boom = t > 60;
            int count = boom ? 60 : 30 + (int) (t / 3);
            for (int k = 0; k < count; k++) {
                int seed = k * 7919 + 13;
                int x = Math.abs((seed * 31) ^ (seed >> 3)) % Math.max(1, w);
                float speed = 3f + (k % 5) * 1.5f;
                float y = h - ((t * speed * 3f + k * 41f) % (h * 1.35f));
                int len = 18 + (k % 7) * 9;
                int col = boom ? argb(170, 230, 255, 140) : argb(150, 90, 255, 110);
                ctx.fill(x, (int) y, x + 1 + (k % 2), (int) y + len, col);
            }
        }

        // --- flashes (relámpagos + el gran flash de la transformación)
        flash(ctx, w, h, t, 28, 8, 150, 255, 150, 150);
        flash(ctx, w, h, t, 38, 8, 150, 255, 150, 170);
        flash(ctx, w, h, t, 50, 6, 200, 255, 200, 190);
        flash(ctx, w, h, t, 60, 20, 255, 255, 255, 255);
        flash(ctx, w, h, t, 100, 10, 220, 255, 120, 120);

        // --- barras de cine
        float bars = Math.min(smooth(t / 15f), 1f - smooth((t - 135f) / 15f));
        int barH = (int) (h * 0.12f * bars);
        ctx.fill(0, 0, w, barH, 0xFF000000);
        ctx.fill(0, h - barH, w, h, 0xFF000000);

        // --- título con efecto "slam"
        if (t >= 66 && t <= 142) {
            float local = t - 66f;
            Text title = Text.translatable("title.legendaryssj.main").formatted(Formatting.BOLD);
            int tw = mc.textRenderer.getWidth(title);
            float scale = local < 5f ? 7f - 4.5f * (local / 5f) : 2.5f + (local - 5f) * 0.008f;
            scale = Math.min(scale, (w * 0.92f) / Math.max(1, tw));

            float alpha = local < 3f ? local / 3f : 1f;
            if (t > 128f) alpha *= 1f - clamp01((t - 128f) / 14f);
            int a = (int) (255 * alpha);

            if (a > 4) {
                MatrixStack m = ctx.getMatrices();
                m.push();
                m.translate(w / 2f, h * 0.60f, 0);
                m.scale(scale, scale, 1f);
                ctx.drawCenteredTextWithShadow(mc.textRenderer, title, 0, -4, argb(a, 100, 255, 90));
                m.pop();

                if (local > 14f) {
                    Text sub = Text.translatable("title.legendaryssj.sub");
                    float sa = Math.min(1f, (local - 14f) / 8f) * alpha;
                    int sA = (int) (255 * sa);
                    if (sA > 4) {
                        m.push();
                        m.translate(w / 2f, h * 0.60f + 24f * scale / 2f, 0);
                        m.scale(1.3f, 1.3f, 1f);
                        ctx.drawCenteredTextWithShadow(mc.textRenderer, sub, 0, 0, argb(sA, 235, 255, 150));
                        m.pop();
                    }
                }
            }
        }
    }

    private static void flash(DrawContext ctx, int w, int h, float t, int start, int dur, int r, int g, int b, int peak) {
        if (t >= start && t < start + dur) {
            float k = 1f - (t - start) / dur;
            ctx.fill(0, 0, w, h, argb((int) (peak * k), r, g, b));
        }
    }
}
