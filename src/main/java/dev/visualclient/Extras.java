package dev.visualclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Дополнительные функции: уведомления, кулдауны, боевые индикаторы и оптимизация. */
public final class Extras {
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF8A8894;
    private static final long START = System.currentTimeMillis();
    private static final long COMBAT_MS = 30_000;

    private record Note(String text, long time) { }

    private static final List<Note> NOTES = new ArrayList<>();
    private static final boolean[] WAS = new boolean[Module.values().length];
    private static final Set<String> EFFECTS = new HashSet<>();
    private static boolean primed, dead;
    private static int hits, combo;
    private static long lastHit, combatUntil;

    /** Прежние настройки графики; null, пока функция выключена. */
    private static Integer oldFps, oldSim;
    private static Boolean oldAo;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity) {
                long now = System.currentTimeMillis();
                combo = now - lastHit < 3000 ? combo + 1 : 1;
                lastHit = now;
                combatUntil = now + COMBAT_MS;
                hits++;
                if (Module.HIT_SOUND.enabled) player.playSound(SoundEvents.ENTITY_ARROW_HIT_PLAYER, 0.4f, 1.3f);
            }
            return ActionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> restore(mc.options));
    }

    public static void tick(MinecraftClient mc) {
        options(mc);
        notifyModules();
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            EFFECTS.clear();
            dead = false;
            return;
        }
        if (p.hurtTime > 0 && p.getAttacker() != null) combatUntil = System.currentTimeMillis() + COMBAT_MS;

        Set<String> now = new HashSet<>();
        for (StatusEffectInstance e : p.getStatusEffects()) {
            if (!e.shouldShowIcon()) continue;
            String name = Hud.effectName(e);
            now.add(name);
            if (!EFFECTS.contains(name)) note("Применён эффект " + name);
        }
        EFFECTS.clear();
        EFFECTS.addAll(now);

        boolean isDead = p.isDead();
        if (isDead && !dead) {
            combatUntil = 0;
            if (Module.DEATH_COORDS.enabled) {
                p.sendMessage(Text.literal("§b[" + Brand.tag() + "]§r Вы умерли: X " + p.getBlockX()
                        + " Y " + p.getBlockY() + " Z " + p.getBlockZ()), false);
            }
        }
        dead = isDead;
        if (isDead && Module.AUTO_RESPAWN.enabled && mc.currentScreen instanceof DeathScreen) {
            p.requestRespawn();
            mc.setScreen(null);
        }
    }

    private static void options(MinecraftClient mc) {
        GameOptions o = mc.options;
        if (o == null) return;
        // Optimizer и FastMode сами управляют этими настройками.
        boolean away = Module.BG_FPS.enabled && !Module.OPTIMIZER.enabled && !mc.isWindowFocused();
        if (away && oldFps == null) {
            oldFps = o.getMaxFps().getValue();
            o.getMaxFps().setValue(15);
        } else if (!away && oldFps != null) {
            o.getMaxFps().setValue(oldFps);
            oldFps = null;
        }
        if (Module.LITE_LIGHT.enabled && oldAo == null) {
            oldAo = o.getAo().getValue();
            o.getAo().setValue(false);
        } else if (!Module.LITE_LIGHT.enabled && oldAo != null) {
            o.getAo().setValue(oldAo);
            oldAo = null;
        }
        if (Module.LOW_SIM.enabled && oldSim == null) {
            oldSim = o.getSimulationDistance().getValue();
            o.getSimulationDistance().setValue(5);
        } else if (!Module.LOW_SIM.enabled && oldSim != null) {
            o.getSimulationDistance().setValue(oldSim);
            oldSim = null;
        }
    }

    private static void restore(GameOptions o) {
        if (oldFps != null) o.getMaxFps().setValue(oldFps);
        if (oldAo != null) o.getAo().setValue(oldAo);
        if (oldSim != null) o.getSimulationDistance().setValue(oldSim);
        oldFps = oldSim = null;
        oldAo = null;
        o.write();
    }

    private static void notifyModules() {
        for (Module m : Module.values()) {
            boolean on = m.enabled;
            if (primed && !Panic.on && on != WAS[m.ordinal()]) {
                note("Функция " + m.title + (on ? " была включена" : " была выключена"));
            }
            WAS[m.ordinal()] = on;
        }
        primed = true;
        if (Panic.on) {
            NOTES.clear();
            primed = false;
        }
    }

    private static void note(String text) {
        NOTES.add(new Note(text, System.currentTimeMillis()));
        while (NOTES.size() > 4) NOTES.remove(0);
    }

    public static void notifications(DrawContext ctx, MinecraftClient mc, Module m) {
        m.width = 0;
        m.height = 0;
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.time() > 2500);
        int cx = Hud.vw(ctx.getScaledWindowWidth()) / 2;
        int y = Hud.vh(ctx.getScaledWindowHeight()) / 2 + 24;
        for (Note n : NOTES) {
            int w = Ui.tw(mc.textRenderer, n.text()) + 24;
            Ui.panel(ctx, cx - w / 2, y, w, 15);
            Ui.rrect(ctx, cx - w / 2 + 6, y + 5, 5, 5, 2, Ui.HUD_BLUE);
            Ui.text(ctx, mc.textRenderer, n.text(), cx - w / 2 + 16, y + 3, WHITE);
            y += 19;
        }
    }

    public static void cooldowns(DrawContext ctx, MinecraftClient mc, Module m, int x, int y) {
        ItemStack[] items = {new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.CHORUS_FRUIT),
                new ItemStack(Items.SHIELD), new ItemStack(Items.GOLDEN_APPLE),
                new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), new ItemStack(Items.WIND_CHARGE)};
        List<String[]> rows = new ArrayList<>();
        for (ItemStack s : items) {
            float left = mc.player.getItemCooldownManager().getCooldownProgress(s, 0f);
            if (left > 0f) rows.add(new String[]{s.getName().getString(), (int) Math.ceil(left * 100) + "%"});
        }
        long combat = combatUntil - System.currentTimeMillis();
        if (combat > 0) rows.add(new String[]{"Combat Timer", String.format("0:%02d", (combat + 999) / 1000)});
        m.width = 110;
        for (String[] r : rows) m.width = Math.max(m.width, Ui.tw(mc.textRenderer, r[0]) + 60);
        m.height = 22 + Math.max(1, rows.size()) * 13 + 3;
        Hud.header(ctx, mc, x, y, m.width, m.height, "Cooldowns");
        int ry = y + 23;
        if (rows.isEmpty()) Ui.text(ctx, mc.textRenderer, "всё готово", x + 8, ry, GREY);
        for (String[] r : rows) {
            Ui.text(ctx, mc.textRenderer, r[0], x + 8, ry + 1, WHITE);
            Ui.chip(ctx, mc.textRenderer, r[1], x + m.width - 6, ry);
            ry += 13;
        }
    }

    public static void inventory(DrawContext ctx, MinecraftClient mc, Module m, int x, int y) {
        m.width = 9 * 18 + 6;
        m.height = 3 * 18 + 6;
        Ui.panel(ctx, x, y, m.width, m.height);
        for (int i = 0; i < 27; i++) {
            ItemStack stack = mc.player.getInventory().getStack(9 + i);
            if (stack.isEmpty()) continue;
            int sx = x + 4 + i % 9 * 18, sy = y + 4 + i / 9 * 18;
            ctx.drawItem(stack, sx, sy);
            ctx.drawStackOverlay(mc.textRenderer, stack, sx, sy);
        }
    }

    public static String session() {
        long s = (System.currentTimeMillis() - START) / 1000;
        return String.format("%d:%02d:%02d  |  ударов %d", s / 3600, s / 60 % 60, s % 60, hits);
    }

    /** Боевые индикаторы поверх экрана. */
    public static void overlay(DrawContext ctx, MinecraftClient mc) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int cx = w / 2, cy = h / 2;
        long now = System.currentTimeMillis();
        if (Module.HIT_MARKER.enabled && now - lastHit < 200) {
            for (int i = 3; i < 7; i++) {
                ctx.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, WHITE);
                ctx.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, WHITE);
                ctx.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, WHITE);
                ctx.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, WHITE);
            }
        }
        if (Module.COMBO.enabled && combo > 1 && now - lastHit < 3000) {
            Ui.ctext(ctx, mc.textRenderer, "Combo x" + combo, cx, cy - 22, Ui.HUD_BLUE);
        }
        if (Module.LOW_HP.enabled && mc.player.getHealth() <= 8f) {
            for (int i = 0; i < 12; i++) {
                int c = Ui.alpha(0xFF2030, 90 - i * 7);
                ctx.fill(0, i * 2, w, i * 2 + 2, c);
                ctx.fill(0, h - i * 2 - 2, w, h - i * 2, c);
            }
        }
        if (Module.TOTEM_COUNT.enabled) {
            int count = 0;
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) count += inv.getStack(i).getCount();
            }
            ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), cx + 10, cy + 6);
            Ui.text(ctx, mc.textRenderer, String.valueOf(count), cx + 27, cy + 11, count == 0 ? 0xFFFF5566 : WHITE);
        }
        if (Module.ARMOR_ALERT.enabled) {
            for (net.minecraft.entity.EquipmentSlot slot : new net.minecraft.entity.EquipmentSlot[]{
                    net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                    net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET}) {
                ItemStack s = mc.player.getEquippedStack(slot);
                if (s.isDamageable() && s.getMaxDamage() - s.getDamage() < s.getMaxDamage() / 10) {
                    Ui.ctext(ctx, mc.textRenderer, "Броня почти сломана: " + s.getName().getString(), cx, h - 70, 0xFFFF5566);
                    break;
                }
            }
        }
    }
}
