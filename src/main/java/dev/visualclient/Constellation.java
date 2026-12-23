package dev.visualclient;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Созвездие боя: каждый удар оставляет звезду, после боя звёзды соединяются и получают имя. */
public final class Constellation {
    private static final long QUIET_MS = 4000, SHOW_MS = 12_000;
    private static final int MAX_STARS = 24;
    private static final String[] FIRST = {"Алый", "Ледяной", "Дикий", "Тихий", "Золотой", "Грозовой", "Лунный", "Огненный"};
    private static final String[] SECOND = {"Волк", "Феникс", "Дракон", "Ворон", "Клинок", "Медведь", "Лис", "Сокол"};

    private static final List<Vec3d> STARS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static Object world;
    private static long lastHit, shownAt;
    private static String name = "";

    public static void init() {
        AttackEntityCallback.EVENT.register((player, w, hand, entity, hit) -> {
            if (w.isClient() && Module.CONSTELLATION.enabled && entity instanceof LivingEntity) {
                if (shownAt != 0 || w != world) reset();
                world = w;
                lastHit = System.currentTimeMillis();
                if (STARS.size() < MAX_STARS) {
                    STARS.add(new Vec3d(entity.getX() + RANDOM.nextGaussian() * 0.35,
                            entity.getY() + entity.getHeight() * (0.3 + RANDOM.nextDouble()),
                            entity.getZ() + RANDOM.nextGaussian() * 0.35));
                }
            }
            return ActionResult.PASS;
        });
    }

    private static void reset() {
        STARS.clear();
        shownAt = 0;
    }

    public static void render(DrawContext ctx, MinecraftClient mc, RenderTickCounter counter) {
        if (STARS.isEmpty()) return;
        if (!Module.CONSTELLATION.enabled || mc.world != world) {
            reset();
            return;
        }
        long now = System.currentTimeMillis();
        if (shownAt == 0 && now - lastHit > QUIET_MS) {
            if (STARS.size() < 3) {
                reset();
                return;
            }
            shownAt = now;
            name = FIRST[RANDOM.nextInt(FIRST.length)] + " " + SECOND[RANDOM.nextInt(SECOND.length)];
        }
        if (shownAt != 0 && now - shownAt > SHOW_MS) {
            reset();
            return;
        }
        if (!mc.options.getPerspective().isFirstPerson()) return;

        Trajectory.Cam cam = new Trajectory.Cam(mc, ctx, counter.getTickProgress(true));
        float alpha = shownAt == 0 ? 1f : Math.min(1f, (SHOW_MS - (now - shownAt)) / 1500f);
        // Линии «дорисовываются» по одной после боя.
        float lines = shownAt == 0 ? 0f : (now - shownAt) / 180f;
        double[] prev = null, top = null;
        for (int i = 0; i < STARS.size(); i++) {
            double[] p = cam.project(STARS.get(i));
            if (p != null) {
                if (prev != null && i <= lines) Trajectory.line(ctx, prev, p, 1.2f, Ui.fade(Config.grad(0.5f), 0.8f * alpha));
                float twinkle = (float) (0.7 + 0.3 * Math.sin(now / 200.0 + i * 1.7));
                int x = (int) p[0], y = (int) p[1];
                int c = Ui.fade(0xFFFFFFFF, alpha * twinkle);
                ctx.fill(x - 3, y, x + 4, y + 1, c);
                ctx.fill(x, y - 3, x + 1, y + 4, c);
                if (top == null || p[1] < top[1]) top = p;
            }
            prev = p;
        }
        if (shownAt != 0 && top != null) {
            Ui.ctext(ctx, mc.textRenderer, "✦ " + name + " · " + STARS.size() + " ★", (int) top[0], (int) top[1] - 16,
                    Ui.fade(0xFFFFFFFF, alpha));
        }
    }
}
