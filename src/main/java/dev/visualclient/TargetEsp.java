package dev.visualclient;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

/** Target ESP: метка на цели под прицелом или последней ударенной. За стенами и на невидимках не рисуется. */
public final class TargetEsp {
    private static final long HOLD_MS = 5000;
    private static LivingEntity target;
    private static long lastSeen;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity le) {
                target = le;
                lastSeen = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    public static void render(DrawContext ctx, MinecraftClient mc, RenderTickCounter counter) {
        if (!Module.TARGET_ESP.enabled || mc.player == null || mc.world == null
                || !mc.options.getPerspective().isFirstPerson()) return;
        long now = System.currentTimeMillis();
        // Пока держится цель, по которой били, прицел на других её не перебивает.
        if ((target == null || now - lastSeen > HOLD_MS) && mc.targetedEntity instanceof LivingEntity le) {
            target = le;
            lastSeen = now;
        } else if (target != null && mc.targetedEntity == target) {
            lastSeen = now;
        }
        if (target == null) return;
        if (now - lastSeen > HOLD_MS || !target.isAlive() || mc.world.getEntityById(target.getId()) != target) {
            target = null;
            return;
        }
        if (target.isInvisible() || !mc.player.canSee(target)) return;

        float tp = counter.getTickProgress(true);
        Trajectory.Cam cam = new Trajectory.Cam(mc, ctx, tp);
        Vec3d base = target.getLerpedPos(tp);
        float health = Math.max(0f, Math.min(1f, target.getHealth() / Math.max(1f, target.getMaxHealth())));
        int color = Ui.mix(0xFFFF4455, 0xFF55E080, health);
        double time = now % 100000L / 1000.0;
        switch (Config.targetEspStyle) {
            case 1 -> square(ctx, cam, base, target.getHeight(), time, color);
            case 2 -> circle(ctx, cam, base, target.getWidth(), target.getHeight(), time, color);
            default -> ghosts(ctx, cam, base, target.getWidth(), target.getHeight(), time, color);
        }
    }

    /** Три «призрака» летают вокруг цели, за каждым тает хвост. */
    private static void ghosts(DrawContext ctx, Trajectory.Cam cam, Vec3d base, double width, double height,
                               double time, int color) {
        for (int g = 0; g < 3; g++) {
            for (int i = 0; i < 16; i++) {
                double t = time * 3.2 - i * 0.055;
                double a = t + g * Math.PI * 2 / 3;
                double y = height * 0.5 + Math.sin(t * 0.9 + g * 2.0) * height * 0.38;
                double[] p = cam.project(base.add(Math.cos(a) * width, y, Math.sin(a) * width));
                if (p == null) continue;
                int r = Math.max(1, 4 - i / 4);
                float fade = 1f - i / 16f;
                Ui.rrect(ctx, (int) p[0] - r - 1, (int) p[1] - r - 1, r * 2 + 2, r * 2 + 2, r + 1, Ui.fade(color, fade * 0.25f));
                Ui.rrect(ctx, (int) p[0] - r / 2 - 1, (int) p[1] - r / 2 - 1, r + 1, r + 1, r, Ui.fade(color, fade));
            }
        }
    }

    /** Вращающийся квадрат из четырёх уголков в центре цели. */
    private static void square(DrawContext ctx, Trajectory.Cam cam, Vec3d base, double height, double time, int color) {
        double[] c = cam.project(base.add(0, height * 0.55, 0));
        double[] up = cam.project(base.add(0, height * 0.9, 0));
        if (c == null || up == null) return;
        double r = Math.max(8, Math.min(70, Math.abs(c[1] - up[1]) * 1.3));
        double turn = Math.sin(time * 1.4) * Math.PI;
        for (int i = 0; i < 4; i++) {
            double a = turn + Math.PI / 4 + i * Math.PI / 2;
            double b = a + Math.PI / 2, d = a - Math.PI / 2;
            double[] p = {c[0] + Math.cos(a) * r, c[1] + Math.sin(a) * r};
            for (double side : new double[]{b, d}) {
                double n = side == b ? a + Math.PI * 0.75 : a - Math.PI * 0.75;
                double[] q = {p[0] + Math.cos(n) * r * 0.45, p[1] + Math.sin(n) * r * 0.45};
                Trajectory.line(ctx, p, q, 5f, Ui.fade(color, 0.25f));
                Trajectory.line(ctx, p, q, 2f, color);
            }
        }
    }

    /** Кольцо ходит по цели снизу вверх. */
    private static void circle(DrawContext ctx, Trajectory.Cam cam, Vec3d base, double width, double height,
                               double time, int color) {
        for (int i = 8; i >= 0; i--) {
            double h = (Math.sin((time - i * 0.04) * 2.6) * 0.5 + 0.5) * height;
            Trajectory.ring(ctx, cam, base.add(0, h, 0), width * 0.9, i == 0 ? 2.6f : 1.5f,
                    Ui.fade(color, i == 0 ? 1f : 0.45f - i * 0.045f));
        }
    }
}
