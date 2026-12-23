package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final int BG = 0xC4101018;
    private static final int WHITE = 0xFFFFFFFF;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        trackClicks(mc);
        if (Panic.on || mc.player == null || mc.options.hudHidden) return;
        if (Module.WINTER.enabled) Winter.render(ctx);
        if (mc.getDebugHud().shouldShowDebugHud()) {
            // F3: название версии снизу по центру, чтобы не наезжать на колонки отладки.
            ctx.drawCenteredTextWithShadow(mc.textRenderer, Brand.F3_TEXT,
                    ctx.getScaledWindowWidth() / 2, ctx.getScaledWindowHeight() - 62, Config.accent());
            return;
        }
        // Траектории считаются в экранных координатах, масштаб HUD на них не действует.
        Disco.render(ctx, mc);
        Season.render(ctx, mc);
        Trajectory.render(ctx, mc, tickCounter);
        Magic.render(ctx, mc, tickCounter);
        TargetEsp.render(ctx, mc, tickCounter);
        Constellation.render(ctx, mc, tickCounter);
        Esp.render(ctx, mc, tickCounter);
        Marks.render(ctx, mc, tickCounter);
        Gm1.render(ctx, mc);
        Freecam.render(ctx, mc);
        Extras.overlay(ctx, mc);
        // Элементы HUD рисуются в «виртуальных» координатах, масштаб задаёт Config.hudScale.
        float s = Config.hudScale;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.scale(s, s);
        try {
            for (Module m : Module.values()) {
                if (m.category == Module.Category.HUD && m.enabled) draw(ctx, mc, m);
            }
        } finally {
            matrices.popMatrix();
        }
    }

    /** Надпись «Jude Client» в правом верхнем углу. Возвращает занятую высоту. */
    public static int drawVersionTag(DrawContext ctx, MinecraftClient mc, int screenW) {
        String text = Brand.VERSION_TEXT;
        int sp = text.indexOf(' ');
        String first = sp < 0 ? text : text.substring(0, sp);
        String rest = sp < 0 ? "" : text.substring(sp);
        // IP сервера рядом с названием: только на сервере и не в режиме стримера.
        ServerInfo server = mc.getCurrentServerEntry();
        String ip = server == null || Module.STREAMER.enabled ? "" : server.address;
        int textW = mc.textRenderer.getWidth(text);
        int w = textW + 14 + (ip.isEmpty() ? 0 : mc.textRenderer.getWidth(ip) + 12);
        int x = screenW - w - 4, y = 4;
        Ui.panel(ctx, x, y, w, 16);
        ctx.drawTextWithShadow(mc.textRenderer, first, x + 7, y + 4, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, rest, x + 7 + mc.textRenderer.getWidth(first), y + 4, WHITE);
        if (!ip.isEmpty()) {
            ctx.fill(x + 7 + textW + 5, y + 4, x + 7 + textW + 6, y + 12, 0x30FFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, ip, x + 7 + textW + 11, y + 4, 0xFFB4B4C0);
        }
        return 20;
    }

    /** Ширина и высота экрана в координатах HUD (с учётом масштаба). */
    public static int vw(int screenWidth) {
        return Math.max(1, Math.round(screenWidth / Config.hudScale));
    }

    public static int vh(int screenHeight) {
        return Math.max(1, Math.round(screenHeight / Config.hudScale));
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, Module m) {
        ClientPlayerEntity p = mc.player;
        switch (m) {
            case WATERMARK -> HudBar.render(ctx, mc, m, clampX(ctx, m), clampY(ctx, m));
            case TARGET_HUD -> TargetHud.render(ctx, mc, m, mc.currentScreen instanceof dev.visualclient.gui.HudEditorScreen
                    || mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen);
            case FPS -> text(ctx, mc, m, "FPS ", String.valueOf(mc.getCurrentFps()));
            case PING -> {
                PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                text(ctx, mc, m, "Ping ", (entry == null ? 0 : entry.getLatency()) + " ms");
            }
            case COORDS -> coords(ctx, mc, m, p);
            case COOLDOWNS -> Extras.cooldowns(ctx, mc, m, clampX(ctx, m), clampY(ctx, m));
            case NOTIFICATIONS -> Extras.notifications(ctx, mc, m);
            case SESSION -> text(ctx, mc, m, "Сессия ", Extras.session());
            case INVENTORY_HUD -> Extras.inventory(ctx, mc, m, clampX(ctx, m), clampY(ctx, m));
            case DIRECTION -> text(ctx, mc, m, "Facing ", p.getHorizontalFacing().asString());
            case CLOCK -> text(ctx, mc, m, "Time ", LocalTime.now().format(TIME));
            case CPS -> text(ctx, mc, m, "CPS ", LEFT.size() + " | " + RIGHT.size());
            case KEYSTROKES -> keystrokes(ctx, mc, m);
            case GPS -> gps(ctx, mc, m, p);
            case KEY_BINDS -> keyBinds(ctx, mc, m);
            case SERVER_IP -> serverIp(ctx, mc, m);
            case STAFF_LIST -> staffList(ctx, mc, m);
            case ARMOR -> armor(ctx, mc, m);
            case POTIONS -> potions(ctx, mc, m);
            case TELEGRAM -> text(ctx, mc, m, "Подписка: ", Subscription.left());
            default -> { }
        }
    }

    private static void text(DrawContext ctx, MinecraftClient mc, Module m, String label, String value) {
        int labelWidth = mc.textRenderer.getWidth(label);
        m.width = labelWidth + mc.textRenderer.getWidth(value) + 16;
        m.height = 16;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);
        ctx.fillGradient(x + 3, y + 4, x + 5, y + m.height - 4, Config.grad(0f), Config.grad(1f));
        ctx.drawTextWithShadow(mc.textRenderer, label, x + 9, y + 4, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, value, x + 9 + labelWidth, y + 4, WHITE);
    }

    /** Название, серверный IP и логотип с шапкой (Santa hat при включённом Winter). */
    private static void watermark(DrawContext ctx, MinecraftClient mc, Module m) {
        if (Config.hudStyle == 1) {
            // Одна строка: Название | FPS | Ping | Время
            PlayerListEntry pe = mc.getNetworkHandler() == null || mc.player == null ? null
                    : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            String rest = mc.getCurrentFps() + " fps  |  " + (pe == null ? 0 : pe.getLatency()) + " ms  |  "
                    + LocalTime.now().format(TIME);
            int nw = mc.textRenderer.getWidth(Brand.name());
            m.width = 10 + nw + 12 + mc.textRenderer.getWidth(rest);
            m.height = 16;
            int x = clampX(ctx, m), y = clampY(ctx, m);
            Ui.panel(ctx, x, y, m.width, m.height);
            ctx.drawTextWithShadow(mc.textRenderer, Brand.first(), x + 5, y + 5, Config.accent());
            ctx.drawTextWithShadow(mc.textRenderer, Brand.second(),
                    x + 5 + mc.textRenderer.getWidth(Brand.first() + " "), y + 5, WHITE);
            ctx.fill(x + 5 + nw + 5, y + 4, x + 5 + nw + 6, y + 12, 0x30FFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, rest, x + 5 + nw + 11, y + 5, 0xFFB4B4C0);
            return;
        }
        String ip = serverAddress(mc);
        int nameW = mc.textRenderer.getWidth(Brand.name());
        int ipW = mc.textRenderer.getWidth(ip);
        int badge = 16;
        int nameX = 4 + badge + 6;
        int divX = nameX + nameW + 7;
        int ipX = divX + 8;
        m.width = ipX + ipW + 8;
        m.height = 22;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);

        // логотип
        int bx = x + 4, by = y + 3;
        Ui.rrect(ctx, bx, by, badge, badge, 4, Config.grad(1f));
        ctx.fillGradient(bx + 2, by + 1, bx + badge - 2, by + badge - 1, Config.grad(0f), Config.grad(1f));
        ctx.drawCenteredTextWithShadow(mc.textRenderer, Brand.tag(), bx + badge / 2, by + 4, 0xFF101015);
        if (Module.WINTER.enabled) santaHat(ctx, bx, by);

        // название
        ctx.drawTextWithShadow(mc.textRenderer, Brand.first(), x + nameX, y + 7, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, Brand.second(), x + nameX + mc.textRenderer.getWidth(Brand.first() + " "),
                y + 7, WHITE);

        // разделитель и IP сервера
        ctx.fill(x + divX, y + 5, x + divX + 1, y + m.height - 5, 0x30FFFFFF);
        boolean online = mc.getCurrentServerEntry() != null;
        ctx.fill(x + ipX - 4, y + 10, x + ipX - 1, y + 13, online ? 0xFF55E080 : 0xFF8A8A96);
        ctx.drawTextWithShadow(mc.textRenderer, ip, x + ipX + 2, y + 7, 0xFFB4B4C0);
    }

    public static String serverAddress(MinecraftClient mc) {
        if (Module.STREAMER.enabled) return "hidden";
        ServerInfo info = mc.getCurrentServerEntry();
        if (info != null) return info.address;
        return mc.isInSingleplayer() ? "Singleplayer" : "Local";
    }

    /** Пиксельная шапка Деда Мороза над левым верхним углом логотипа. */
    private static void santaHat(DrawContext ctx, int bx, int by) {
        int red = 0xFFE53B3B, dark = 0xFFB82A2A, white = 0xFFFFFFFF;
        ctx.fill(bx + 3, by - 4, bx + 10, by - 3, red);
        ctx.fill(bx + 2, by - 3, bx + 11, by - 2, red);
        ctx.fill(bx + 1, by - 2, bx + 12, by - 1, dark);
        ctx.fill(bx + 1, by - 1, bx + 13, by, red);
        ctx.fill(bx + 9, by - 6, bx + 12, by - 4, red);
        ctx.fill(bx + 11, by - 7, bx + 14, by - 5, white);
        ctx.fill(bx, by, bx + 14, by + 2, white);
    }

    /** GPS: большая стрелка над прицелом и расстояние в метрах под ней. */
    private static void gps(DrawContext ctx, MinecraftClient mc, Module m, ClientPlayerEntity p) {
        m.width = 0;
        m.height = 0;
        if (!Gps.active) return;
        float diff = Gps.diff(p);
        int color = Math.abs(diff) < 12f ? 0xFF55E080 : Config.accent();
        int cx = vw(ctx.getScaledWindowWidth()) / 2, cy = vh(ctx.getScaledWindowHeight()) / 2 - 40;
        float bob = (float) Math.sin(System.currentTimeMillis() / 260.0) * 1.2f;

        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy + bob);
        matrices.rotate((float) Math.toRadians(diff));
        matrices.pushMatrix();
        matrices.scale(1.4f, 1.4f);
        arrowShape(ctx, 0xFF000000);
        matrices.popMatrix();
        arrowShape(ctx, color);
        matrices.popMatrix();

        String dist = Gps.distance(p) + " м";
        int tw = mc.textRenderer.getWidth(dist);
        Ui.rrect(ctx, cx - tw / 2 - 5, cy + 17, tw + 10, 13, 3, BG);
        ctx.fill(cx - tw / 2 - 3, cy + 29, cx + tw / 2 + 3, cy + 30, color);
        ctx.drawTextWithShadow(mc.textRenderer, dist, cx - tw / 2, cy + 20, WHITE);
    }

    /** Стрелка вверх вокруг точки (0, 0): наконечник и ножка из прямоугольников. */
    private static void arrowShape(DrawContext ctx, int color) {
        for (int r = 0; r < 10; r++) ctx.fill(-r, -12 + r, r + 1, -11 + r, color);
        ctx.fill(-3, -2, 4, 9, color);
    }

    /** Окно Key binds: все функции с бинд-клавишей и их состояние, плюс бинды на команды. */
    /** Отдельное окно с адресом сервера. В режиме Streamer адрес скрыт. */
    private static void serverIp(DrawContext ctx, MinecraftClient mc, Module m) {
        ServerInfo server = mc.getCurrentServerEntry();
        String ip = server == null ? (mc.isInSingleplayer() ? "Одиночная игра" : "-")
                : Module.STREAMER.enabled ? "скрыто" : server.address;
        int title = mc.textRenderer.getWidth("Server IP");
        m.width = Math.max(title, mc.textRenderer.getWidth(ip)) + 16;
        m.height = 19 + 12 + 3;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);
        ctx.drawTextWithShadow(mc.textRenderer, "Server IP", x + 8, y + 5, Config.accent());
        ctx.fill(x + 6, y + 16, x + m.width - 6, y + 17, 0x30FFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, ip, x + 8, y + 21, 0xFFFFFFFF);
    }

    private static void keyBinds(DrawContext ctx, MinecraftClient mc, Module m) {
        List<String[]> rows = new ArrayList<>();
        for (Module f : Module.values()) {
            if (f.key >= 0 && f != Module.HUD_SCALE) rows.add(new String[]{f.title, Binds.name(f.key), f.enabled ? "1" : "0"});
        }
        Config.comBinds().forEach((k, v) -> rows.add(new String[]{Ui.trim(mc.textRenderer, v, 70), Binds.name(k), "1"}));
        int w = 100;
        for (String[] r : rows) w = Math.max(w, Ui.tw(mc.textRenderer, r[0]) + Ui.tw(mc.textRenderer, r[1]) + 36);
        m.width = w;
        m.height = 22 + Math.max(1, rows.size()) * 13 + 3;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        header(ctx, mc, x, y, m.width, m.height, "Keybinds");
        int ry = y + 23;
        if (rows.isEmpty()) Ui.text(ctx, mc.textRenderer, "нет биндов", x + 8, ry, 0xFF8A8894);
        for (String[] r : rows) {
            Ui.text(ctx, mc.textRenderer, r[0], x + 8, ry + 1, r[2].equals("1") ? WHITE : 0xFF8A8894);
            Ui.chip(ctx, mc.textRenderer, r[1], x + m.width - 6, ry);
            ry += 13;
        }
    }

    /** Заголовок панели: синий значок, название и разделитель. */
    static void header(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, String title) {
        Ui.panel(ctx, x, y, w, h);
        Ui.rrect(ctx, x + 8, y + 6, 7, 7, 3, Ui.HUD_BLUE);
        Ui.btext(ctx, mc.textRenderer, title, x + 20, y + 5, WHITE);
        ctx.fill(x + 6, y + 18, x + w - 6, y + 19, 0x18FFFFFF);
    }

    private static void coords(DrawContext ctx, MinecraftClient mc, Module m, ClientPlayerEntity p) {
        String[] v = {"X " + p.getBlockX(), "Y " + p.getBlockY(), "Z " + p.getBlockZ()};
        int w = 26 + Ui.btw(mc.textRenderer, "Coordinates");
        for (String s : v) w += Ui.tw(mc.textRenderer, s) + 12;
        m.width = w + 4;
        m.height = 19;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);
        Ui.rrect(ctx, x + 8, y + 6, 7, 7, 3, Ui.HUD_BLUE);
        Ui.btext(ctx, mc.textRenderer, "Coordinates", x + 20, y + 5, WHITE);
        int cx = x + 26 + Ui.btw(mc.textRenderer, "Coordinates");
        for (String s : v) {
            int cw = Ui.tw(mc.textRenderer, s) + 8;
            Ui.chip(ctx, mc.textRenderer, s, cx + cw, y + 4);
            cx += cw + 4;
        }
    }

    /** Staff list: админы и модераторы в сети. SPEC: стафф в режиме наблюдателя. */
    private static void staffList(DrawContext ctx, MinecraftClient mc, Module m) {
        List<StaffList.Row> rows = StaffList.rows(mc);
        String title = "Staff (" + rows.size() + ")";
        int specW = mc.textRenderer.getWidth("SPEC");
        int w = mc.textRenderer.getWidth(title) + 16;
        for (StaffList.Row r : rows) {
            w = Math.max(w, mc.textRenderer.getWidth(r.label()) + 18 + (r.spectator() ? specW + 6 : 0));
        }
        m.width = w;
        m.height = 19 + Math.max(1, rows.size()) * 12 + 3;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.staffPanel(ctx, x, y, m.width, m.height);
        ctx.drawTextWithShadow(mc.textRenderer, title, x + 8, y + 5, Config.accent());
        ctx.fill(x + 6, y + 16, x + m.width - 6, y + 17, 0x30FFFFFF);
        int ry = y + 21;
        if (rows.isEmpty()) {
            ctx.drawTextWithShadow(mc.textRenderer, "никого нет в сети", x + 8, ry, 0xFF8A8A96);
            return;
        }
        for (StaffList.Row r : rows) {
            ctx.fill(x + 4, ry, x + 5, ry + 9, r.spectator() ? 0xFFFFD35A : 0xFF55E080);
            ctx.drawTextWithShadow(mc.textRenderer, r.label(), x + 8, ry + 1, WHITE);
            if (r.spectator()) {
                ctx.drawTextWithShadow(mc.textRenderer, "SPEC", x + m.width - 7 - specW, ry + 1, 0xFFFFD35A);
            }
            ry += 12;
        }
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, Module m) {
        m.width = 62;
        m.height = 62;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        key(ctx, mc, x + 21, y, 20, "W", mc.options.forwardKey);
        key(ctx, mc, x, y + 21, 20, "A", mc.options.leftKey);
        key(ctx, mc, x + 21, y + 21, 20, "S", mc.options.backKey);
        key(ctx, mc, x + 42, y + 21, 20, "D", mc.options.rightKey);
        key(ctx, mc, x, y + 42, 62, "SPACE", mc.options.jumpKey);
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, int w, String name, KeyBinding key) {
        boolean down = key.isPressed();
        Ui.rrect(ctx, x, y, w, 20, 4, down ? Ui.alpha(Config.accent(), 0xD0) : BG);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, name, x + w / 2, y + 6, down ? 0xFF101015 : WHITE);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Module m) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        m.width = slots.length * 18;
        m.height = 18;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x - 2, y - 2, m.width + 4, m.height + 4);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x + i * 18 + 1, y + 1);
            ctx.drawStackOverlay(mc.textRenderer, stack, x + i * 18 + 1, y + 1);
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, Module m) {
        List<StatusEffectInstance> list = new ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) if (e.shouldShowIcon()) list.add(e);
        m.width = 110;
        for (StatusEffectInstance e : list) m.width = Math.max(m.width, Ui.tw(mc.textRenderer, effectName(e)) + 62);
        m.height = 22 + Math.max(1, list.size()) * 13 + 3;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        header(ctx, mc, x, y, m.width, m.height, "Potions");
        int ry = y + 23;
        if (list.isEmpty()) Ui.text(ctx, mc.textRenderer, "нет эффектов", x + 8, ry, 0xFF8A8894);
        for (StatusEffectInstance e : list) {
            int color = 0xFF000000 | e.getEffectType().value().getColor();
            Ui.rrect(ctx, x + 8, ry + 2, 6, 6, 2, color);
            Ui.text(ctx, mc.textRenderer, effectName(e), x + 18, ry + 1, WHITE);
            String time = e.isInfinite() ? "∞"
                    : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            Ui.chip(ctx, mc.textRenderer, time, x + m.width - 9, ry);
            ctx.fill(x + m.width - 7, ry + 1, x + m.width - 6, ry + 10, color);
            ry += 13;
        }
    }

    static String effectName(StatusEffectInstance e) {
        String name = e.getEffectType().value().getName().getString();
        return e.getAmplifier() > 0 ? name + " " + (e.getAmplifier() + 1) : name;
    }

    public static void crosshair(DrawContext ctx) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int c = Config.accent();
        ctx.fill(cx - 6, cy, cx - 2, cy + 1, c);
        ctx.fill(cx + 3, cy, cx + 7, cy + 1, c);
        ctx.fill(cx, cy - 6, cx + 1, cy - 2, c);
        ctx.fill(cx, cy + 3, cx + 1, cy + 7, c);
        ctx.fill(cx, cy, cx + 1, cy + 1, c);
    }

    private static int clampX(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.x, vw(ctx.getScaledWindowWidth()) - m.width));
    }

    private static int clampY(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.y, vh(ctx.getScaledWindowHeight()) - m.height));
    }

    private static void trackClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long window = GLFW.glfwGetCurrentContext();
        boolean inGame = window != 0 && mc.currentScreen == null;
        boolean l = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }
}
