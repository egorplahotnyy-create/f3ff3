package dev.visualclient.gui;

import dev.visualclient.AutoFriend;
import dev.visualclient.Binds;
import dev.visualclient.Brand;
import dev.visualclient.Config;
import dev.visualclient.Marks;
import dev.visualclient.Module;
import dev.visualclient.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int GAP = 4, HEAD = 22, ROW = 15, COUNT = 7, MARKS = 4, FRIENDS = 5, CFG = 6, SIDE = 62;
    private static final int PANEL = 0xF2121013, ROW_BG = 0x16FFFFFF, WHITE = 0xFFFFFFFF, GREY = 0xFF9A9CAC;
    private static final int ACCENT = 0xFFA98BE8, PINK = 0xFFD58BD0;
    private static int tab;
    private static final int[] scroll = new int[COUNT];
    private static Module expanded;

    private record Hit(int x, int y, int w, int h, IntConsumer action) { }

    private final List<Hit> hits = new ArrayList<>();
    private final int[] maxScroll = new int[COUNT];
    private final boolean[] down = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private Module hovered, binding;
    private TextFieldWidget search, markName, markCoords, friendNick, cfgName;
    private String status = "";
    private int statusColor = WHITE;
    private long statusUntil;
    private int clipTop, clipBottom;

    public ClickGuiScreen() {
        super(Text.literal(Brand.name()));
    }

    private int pw() { return Math.min(430, width - 12 - SIDE); }
    private int ph() { return Math.max(120, Math.min(260, height - 62)); }
    private int px() { return (width - pw() - SIDE) / 2 + SIDE; }
    private int py() { return Math.max(4, (height - ph() - 50) / 2); }
    private int dockY() { return py() + ph() + 6; }
    private int footY() { return dockY() + 2; }

    private TextFieldWidget field(TextFieldWidget old, int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x + 4, y + 3, w - 8, 11, Text.literal(hint));
        f.setPlaceholder(Text.literal(hint));
        f.setMaxLength(max);
        f.setDrawsBackground(false);
        f.setText(old == null ? "" : old.getText());
        addDrawableChild(f);
        return f;
    }

    private void input(DrawContext ctx, TextFieldWidget f, int mx, int my, float delta) {
        Ui.rrect(ctx, f.getX() - 4, f.getY() - 3, f.getWidth() + 8, 14, 3, f.isFocused() ? 0xF02C2852 : 0xF0201C3A);
        f.render(ctx, mx, my, delta);
    }

    @Override
    protected void init() {
        search = field(search, px() + 8, py() + 6, pw() - 16, "Поиск...", 24);
        int sx = px() + (pw() - 200) / 2, fy = py() + 30;
        markName = field(markName, sx, fy, 200, "Название", 24);
        markCoords = field(markCoords, sx, fy + 17, 200, "X Y Z", 40);
        friendNick = field(friendNick, sx, fy, 200, "Ник друга", 16);
        cfgName = field(cfgName, sx, fy, 200, "Имя", 16);
        long window = GLFW.glfwGetCurrentContext();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            down[k] = window != 0 && GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
        }
    }

    private boolean typing() {
        return search.isFocused() || markName.isFocused() || markCoords.isFocused() || friendNick.isFocused() || cfgName.isFocused();
    }

    private void setStatus(String text, int color) {
        status = text;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 3500;
    }

    /** Кликабельная область: обрезается по видимой части панели. */
    private boolean area(int mx, int my, int x, int y, int w, int h, IntConsumer action) {
        int top = Math.max(y, clipTop), bottom = Math.min(y + h, clipBottom);
        if (bottom <= top) return false;
        hits.add(new Hit(x, top, w, bottom - top, action));
        return Ui.in(mx, my, x, top, w, bottom - top);
    }

    private void chipRow(DrawContext ctx, int mx, int my, int x, int y, int w, String label, boolean on, Runnable run) {
        boolean hot = area(mx, my, x, y, w, 12, b -> run.run());
        Ui.rrect(ctx, x, y, w, 12, 3, on ? Ui.alpha(ACCENT, 0x70) : hot ? 0x28FFFFFF : 0x0CFFFFFF);
        Ui.text(ctx, textRenderer, Ui.trim(textRenderer, label, w - 8), x + 4, y + 2, on ? WHITE : GREY);
    }

    private static boolean hasSettings(Module m) {
        return switch (m) {
            case TARGET_ESP, OPTIMIZER, ACCESSORIES, VIEW_MODEL, ZOOM, TARGET_HUD, SWING_ANIM, TRAJECTORY, TALLIK, AUTO_DUEL, ESP, HUD_SCALE, FREECAM, GM1 -> true;
            default -> false;
        };
    }

    /** Раскрытые настройки под функцией. Возвращает новый y. */
    private int settings(DrawContext ctx, int mx, int my, int x, int y, int w, Module m, boolean dry) {
        List<String> names = new ArrayList<>();
        List<Boolean> on = new ArrayList<>();
        List<Runnable> run = new ArrayList<>();
        BiConsumer<String, Runnable> add = (n, r) -> { names.add(n); on.add(false); run.add(r); };
        add.accept(binding == m ? "Нажмите клавишу..." : "Бинд: " + Binds.name(m.key), () -> binding = m);
        String[] modes = null;
        int current = 0;
        IntConsumer pick = null;
        switch (m) {
            case TARGET_ESP -> { modes = Config.TARGET_ESP_STYLES; current = Config.targetEspStyle; pick = i -> Config.targetEspStyle = i; }
            case TARGET_HUD -> { modes = Config.TARGET_STYLES; current = Config.targetStyle; pick = i -> Config.targetStyle = i; }
            case SWING_ANIM -> {
                modes = Config.SWING_MODES; current = Config.swingMode; pick = i -> Config.swingMode = i;
                add.accept("Размер: " + Config.swingScale + "%",
                        () -> Config.swingScale = Config.swingScale <= 50 ? 100 : Config.swingScale - 10);
            }
            case ACCESSORIES -> add.accept("Выбрать с картинками", () -> client.setScreen(new AccessoriesScreen(this)));
            case OPTIMIZER -> add.accept("Цель: " + Config.optimizerFps + " FPS (ступень " + dev.visualclient.Optimizer.level + ")",
                    () -> Config.optimizerFps = Config.optimizerFps < 60 ? 60 : Config.optimizerFps < 90 ? 90
                            : Config.optimizerFps < 120 ? 120 : Config.optimizerFps < 144 ? 144 : 60);
            case TRAJECTORY -> { modes = Config.TRAJ_MODES; current = Config.trajMode; pick = i -> Config.trajMode = i; }
            case TALLIK -> {
                modes = Config.TALLIK_MODES; current = Config.tallikMode; pick = i -> Config.tallikMode = i;
                add.accept("HP <= " + Config.tallikHealth,
                        () -> Config.tallikHealth = Config.tallikHealth >= 14 ? 4 : Config.tallikHealth + 2);
            }
            case ZOOM -> add.accept("Зум: x" + Config.zoom, ClickGuiScreen::nextZoom);
            case AUTO_DUEL -> add.accept("Интервал: " + Config.autoDuelSeconds + "s", () -> dev.visualclient.AutoDuel.nextInterval());
            case FREECAM -> add.accept(String.format("Скорость: %.1f", Config.freecamSpeed / 0.1f), () -> dev.visualclient.Freecam.nextSpeed());
            case GM1 -> add.accept(String.format("Скорость: %.2f", Config.gm1Speed), () -> dev.visualclient.Gm1.nextSpeed());
            case ESP -> {
                add.accept(String.format("Больше (x%.1f)", Config.espScale), () -> Config.setEspScale(Config.espScale + 0.1f));
                add.accept("Меньше", () -> Config.setEspScale(Config.espScale - 0.1f));
            }
            case HUD_SCALE -> {
                add.accept(String.format("Больше (x%.1f)", Config.hudScale), () -> Config.setHudScale(Config.hudScale + 0.1f));
                add.accept("Меньше", () -> Config.setHudScale(Config.hudScale - 0.1f));
            }
            case VIEW_MODEL -> {
                String[] axis = {"В стороны", "Вверх/вниз", "Вперёд/назад", "Размер"};
                for (int i = 0; i < 4; i++) {
                    int k = i;
                    add.accept(axis[i] + " + (" + Config.vm[i] / 10f + ")", () -> Config.vm[k] = Math.min(k == 3 ? 15 : 10, Config.vm[k] + 1));
                    add.accept(axis[i] + " -", () -> Config.vm[k] = Math.max(k == 3 ? 3 : -10, Config.vm[k] - 1));
                }
                add.accept("Сброс", () -> Config.vm = new int[]{0, 0, 0, 10});
            }
            default -> { }
        }
        if (modes != null) {
            for (int i = 0; i < modes.length; i++) {
                int index = i;
                IntConsumer p = pick;
                names.add(modes[i]);
                on.add(i == current);
                run.add(() -> p.accept(index));
            }
        }
        for (int i = 0; i < names.size(); i++) {
            if (!dry) chipRow(ctx, mx, my, x + 3, y, w - 6, names.get(i), on.get(i), run.get(i));
            y += 13;
        }
        return y + 2;
    }

    private List<String> wrap(String text, int w) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String t = cur.length() == 0 ? word : cur + " " + word;
            if (cur.length() > 0 && Ui.tw(textRenderer, t) > w) {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(t);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > 3) {
            List<String> cut = new ArrayList<>(out.subList(0, 3));
            cut.set(2, Ui.trim(textRenderer, cut.get(2) + "…", w));
            return cut;
        }
        return out;
    }

    /** Карточки функций в три колонки: название, бинд, галочка, описание и настройки. */
    private int cards(DrawContext ctx, int mx, int my, int x, int y, int w, List<Module> list) {
        int gap = 6, cw = (w - gap * 2) / 3, head = 17;
        int[] col = {y, y, y};
        for (Module m : list) {
            int c = 0;
            if (col[1] < col[c]) c = 1;
            if (col[2] < col[c]) c = 2;
            int cx = x + c * (cw + gap), cy = col[c];
            List<String> lines = wrap(m.description, cw - 12);
            int body = lines.size() * 9 + 5;
            boolean open = expanded == m;
            int extra = open ? settings(null, 0, 0, cx, 0, cw, m, true) : 0;
            int h = head + body + extra;
            boolean hot = Ui.in(mx, my, cx, cy, cw, h) && my >= clipTop && my < clipBottom;
            Ui.rrect(ctx, cx, cy, cw, h, 5, hot ? 0xFF201C21 : 0xFF181519);
            if (m.enabled) ctx.fill(cx + 6, cy, cx + cw - 6, cy + 1, Ui.alpha(ACCENT, 0xC0));

            String bl = binding == m ? "..." : m.key < 0 ? "NONE" : Binds.name(m.key).toUpperCase();
            int chipW = Ui.tw(textRenderer, bl) + 8;
            int bx = cx + cw - 15, by = cy + 4, chipX = bx - 5 - chipW;
            boolean dots = hasSettings(m);
            Ui.btext(ctx, textRenderer, Ui.trim(textRenderer, m.title, chipX - cx - (dots ? 20 : 10)), cx + 6, cy + 5,
                    m.enabled ? WHITE : 0xFFD0D2DE);
            if (dots) Ui.text(ctx, textRenderer, "...", chipX - 13, cy + 3, GREY);
            Ui.rrect(ctx, chipX, cy + 4, chipW, 10, 3, binding == m ? Ui.alpha(ACCENT, 0x90) : 0xFF222530);
            Ui.text(ctx, textRenderer, bl, chipX + 4, cy + 5, binding == m ? WHITE : GREY);

            Ui.rrect(ctx, bx, by, 9, 9, 2, m.enabled ? ACCENT : 0xFF2B262D);
            if (m.enabled) Ui.hgrad(ctx, bx + 1, by + 1, 7, 7, ACCENT, PINK, 1f);
            if (m.enabled) {
                int[][] ck = {{2, 4}, {3, 5}, {4, 4}, {5, 3}, {6, 2}};
                for (int[] p : ck) ctx.fill(bx + p[0], by + p[1], bx + p[0] + 1, by + p[1] + 1, WHITE);
            }
            for (int i = 0; i < lines.size(); i++) {
                Ui.text(ctx, textRenderer, lines.get(i), cx + 6, cy + head + 2 + i * 9, 0xFF8D90A0);
            }
            area(mx, my, chipX, cy + 3, chipW, 12, b -> binding = m);
            area(mx, my, bx - 2, cy + 2, 13, 14, b -> m.enabled = !m.enabled);
            if (open) settings(ctx, mx, my, cx, cy + head + body, cw, m, false);
            boolean over = area(mx, my, cx, cy, cw, h, button -> {
                // ЛКМ: вкл/выкл, ПКМ: настройки, СКМ: бинд
                if (button == 2) binding = m;
                else if (button == 1 || m == Module.HUD_SCALE) expanded = expanded == m ? null : m;
                else m.enabled = !m.enabled;
            });
            if (over) hovered = m;
            col[c] += h + gap;
        }
        return Math.max(col[0], Math.max(col[1], col[2]));
    }

    private int marks(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (Marks.Mark m : new ArrayList<>(Marks.all())) {
            int ry = y;
            boolean hot = area(mx, my, x, ry, w, 23, b -> {
                if (mx >= x + w - 14) {
                    Marks.remove(m);
                    setStatus("Метка удалена: " + m.name, 0xFFFFC857);
                } else {
                    Marks.select(m);
                    setStatus("Ведём к метке: " + m.name, 0xFF55E080);
                }
            });
            Ui.rrect(ctx, x, ry, w, 23, 3, hot ? 0x24FFFFFF : ROW_BG);
            String sub = Marks.coordsText(m) + (client != null && client.player != null ? "  " + Marks.distance(m, client.player) + "м" : "");
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, m.name, w - 20), x + 5, ry + 3, WHITE);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, sub, w - 10), x + 5, ry + 13, GREY);
            Ui.text(ctx, textRenderer, "x", x + w - 9, ry + 3, 0xFFFF8899);
            y += 25;
        }
        return y;
    }

    private int friends(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (String nick : new ArrayList<>(Config.whitelist())) {
            int ry = y;
            boolean hot = area(mx, my, x, ry, w, ROW - 2, b -> {
                Config.whitelistRemove(nick);
                setStatus("Убран из друзей: " + nick, 0xFFFFC857);
            });
            Ui.rrect(ctx, x, ry, w, ROW - 2, 3, hot ? 0x40FF5566 : ROW_BG);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, nick, w - 20), x + 5, ry + 3, 0xFF8DF0AE);
            Ui.text(ctx, textRenderer, "x", x + w - 9, ry + 3, GREY);
            y += ROW;
        }
        return y;
    }

    /** Клик по имени загружает конфиг, по крестику удаляет. */
    private int configs(DrawContext ctx, int mx, int my, int x, int y, int w) {
        for (String name : Config.profiles()) {
            boolean hot = area(mx, my, x, y, w, ROW - 2, b -> {
                if (mx >= x + w - 14) {
                    Config.deleteProfile(name);
                    setStatus("Удалён: " + name, 0xFFFFC857);
                } else if (Config.loadProfile(name)) {
                    Config.save();
                    setStatus("Загружен: " + name, 0xFF55E080);
                }
            });
            Ui.rrect(ctx, x, y, w, ROW - 2, 3, hot ? 0x24FFFFFF : ROW_BG);
            Ui.text(ctx, textRenderer, Ui.trim(textRenderer, name, w - 20), x + 5, y + 3, WHITE);
            Ui.text(ctx, textRenderer, "x", x + w - 9, y + 3, 0xFFFF8899);
            y += ROW;
        }
        return y;
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, String label, Runnable run) {
        boolean hot = area(mx, my, x, y, w, 14, b -> run.run());
        Ui.rrect(ctx, x, y, w, 14, 3, hot ? Ui.alpha(ACCENT, 0x80) : Ui.alpha(ACCENT, 0x40));
        Ui.ctext(ctx, textRenderer, Ui.trim(textRenderer, label, w - 4), x + w / 2, y + 3, WHITE);
    }

    private void selectTab(int i) {
        tab = i;
        for (TextFieldWidget f : new TextFieldWidget[]{search, markName, markCoords, friendNick, cfgName}) f.setFocused(false);
        setFocused(null);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        hits.clear();
        hovered = null;
        ctx.fill(0, 0, width, height, 0x70000000);
        Module.Category[] cats = Module.Category.values();
        int x0 = px(), y0 = py(), pw = pw(), ph = ph();
        Ui.rrect(ctx, x0 - 1, y0 - 1, pw + 2, ph + 2, 8, 0x26FFFFFF);
        Ui.rrect(ctx, x0, y0, pw, ph, 7, PANEL);
        clipTop = 0;
        clipBottom = height;
        input(ctx, search, mouseX, mouseY, delta);

        int top = y0 + 26, bottom = y0 + ph - 6, cx = x0 + 8, cw = pw - 16;
        boolean searching = !search.getText().isBlank();
        int end;
        if (searching || tab < cats.length) {
            List<Module> list = new ArrayList<>();
            String q = search.getText().trim().toLowerCase();
            for (Module m : Module.values()) {
                if (searching ? m.title.toLowerCase().contains(q) || m.description.toLowerCase().contains(q) : m.category == cats[tab]) list.add(m);
            }
            clipTop = top;
            clipBottom = bottom;
            ctx.enableScissor(x0, top, x0 + pw, bottom);
            end = cards(ctx, mouseX, mouseY, cx, top - scroll[tab], cw, list);
            ctx.disableScissor();
        } else {
            int sx = x0 + (pw - 200) / 2, fy = top + 4, start;
            if (tab == MARKS) {
                input(ctx, markName, mouseX, mouseY, delta);
                input(ctx, markCoords, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, sx, fy + 34, 200, "Добавить", this::doneMark);
                start = fy + 52;
            } else if (tab == FRIENDS) {
                input(ctx, friendNick, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, sx, fy + 17, 200, "Добавить", this::doneFriend);
                start = fy + 35;
            } else {
                input(ctx, cfgName, mouseX, mouseY, delta);
                button(ctx, mouseX, mouseY, sx, fy + 17, 200, "Сохранить", () -> {
                    String n = cfgName.getText().isBlank() ? "default" : cfgName.getText().trim();
                    setStatus("Сохранено: " + Config.saveProfile(n), 0xFF55E080);
                });
                start = fy + 35;
            }
            clipTop = start;
            clipBottom = bottom;
            ctx.enableScissor(x0, start, x0 + pw, bottom);
            int y = start - scroll[tab];
            end = tab == MARKS ? marks(ctx, mouseX, mouseY, sx, y, 200)
                    : tab == FRIENDS ? friends(ctx, mouseX, mouseY, sx, y, 200)
                    : configs(ctx, mouseX, mouseY, sx, y, 200);
            ctx.disableScissor();
        }
        maxScroll[tab] = Math.max(0, end + scroll[tab] - clipBottom);
        scroll[tab] = Math.min(scroll[tab], maxScroll[tab]);

        // Боковая панель вкладок слева, как отдельная колонка
        clipTop = 0;
        clipBottom = height;
        String[] names = new String[COUNT];
        for (int i = 0; i < COUNT; i++) names[i] = i < cats.length ? cats[i].label : i == MARKS ? "Метки" : i == FRIENDS ? "Друзья" : "Конфиги";
        int sideX = x0 - SIDE;
        Ui.rrect(ctx, sideX, y0, SIDE - 6, 24, 5, PANEL);
        Ui.btext(ctx, textRenderer, Brand.tag(), sideX + (SIDE - 6 - Ui.btw(textRenderer, Brand.tag())) / 2, y0 + 8, PINK);
        Ui.rrect(ctx, sideX, y0 + 28, SIDE - 6, COUNT * 16 + 6, 5, PANEL);
        for (int i = 0; i < COUNT; i++) {
            int idx = i, ty = y0 + 31 + i * 16;
            boolean hot = area(mouseX, mouseY, sideX + 3, ty, SIDE - 12, 15, b -> selectTab(idx));
            if (tab == i || hot) Ui.rrect(ctx, sideX + 3, ty, SIDE - 12, 15, 4, tab == i ? 0xFF2B262D : 0x18FFFFFF);
            if (tab == i) ctx.fill(sideX + 4, ty + 3, sideX + 5, ty + 12, PINK);
            Ui.text(ctx, textRenderer, names[i], sideX + 9, ty + 3, tab == i ? WHITE : GREY);
        }

        int right = width / 2 + 66, left = width / 2 - 66;
        button(ctx, mouseX, mouseY, left - 76 - 70, footY(), 66, "SoundPad", () -> client.setScreen(new SoundPadScreen(this)));
        button(ctx, mouseX, mouseY, left - 76, footY(), 76, "HUD: " + (Config.hudStyle == 1 ? "Flat" : "Glass"),
                () -> Config.hudStyle = 1 - Config.hudStyle);
        button(ctx, mouseX, mouseY, right, footY(), 82, "Theme: " + Config.THEMES[Config.theme],
                () -> Config.theme = (Config.theme + 1) % Config.THEMES.length);
        String info = System.currentTimeMillis() < statusUntil ? status
                : hovered != null ? hovered.description : "ЛКМ: вкл  ПКМ: настройки  СКМ: бинд  |  HUD двигается в чате (T)";
        Ui.ctext(ctx, textRenderer, Ui.trim(textRenderer, info, width - 8), width / 2, footY() + 20,
                System.currentTimeMillis() < statusUntil ? statusColor : GREY);
        pollKeys();
    }

    private void doneMark() {
        String err = Marks.add(markName.getText(), markCoords.getText());
        if (err != null) {
            setStatus(err, 0xFFFF5566);
            return;
        }
        setStatus("Метка поставлена", 0xFF55E080);
        markName.setText("");
        markCoords.setText("");
    }

    private void doneFriend() {
        String nick = friendNick.getText().trim();
        if (!nick.matches("[A-Za-z0-9_]{1,16}")) {
            setStatus("Ник: 1-16 символов, латиница, цифры, _", 0xFFFF5566);
            return;
        }
        if (Config.isWhitelisted(nick)) {
            Config.whitelistRemove(nick);
            setStatus("Убран из друзей: " + nick, 0xFFFFC857);
        } else {
            Config.whitelistAdd(nick);
            setStatus("Добавлен в друзья: " + nick, 0xFF55E080);
        }
        friendNick.setText("");
    }

    /** Нажатие клавиши над функцией назначает бинд; закрытие по клавише меню (I). */
    private void pollKeys() {
        long window = GLFW.glfwGetCurrentContext();
        if (window == 0) return;
        if (typing()) {
            for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) down[k] = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
            return;
        }
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean d = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
            if (d && !down[k]) {
                if (k == GLFW.GLFW_KEY_I || k == dev.visualclient.VisualClient.guiKeyCode()) {
                    close();
                    return;
                }
                Module t = binding != null ? binding : hovered;
                if (t != null && k != GLFW.GLFW_KEY_ESCAPE) {
                    t.key = (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE) ? -1 : k;
                    binding = null;
                }
            }
            down[k] = d;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        TextFieldWidget picked = null;
        TextFieldWidget[] active = tab == MARKS ? new TextFieldWidget[]{search, markName, markCoords}
                : tab == FRIENDS ? new TextFieldWidget[]{search, friendNick}
                : tab == CFG ? new TextFieldWidget[]{search, cfgName} : new TextFieldWidget[]{search};
        for (TextFieldWidget f : new TextFieldWidget[]{search, markName, markCoords, friendNick, cfgName}) f.setFocused(false);
        for (TextFieldWidget f : active) {
            if (Ui.in(mx, my, f.getX(), f.getY(), f.getWidth(), f.getHeight())) picked = f;
        }
        setFocused(picked);
        if (picked != null) {
            picked.setFocused(true);
            return picked.mouseClicked(click, doubled);
        }
        for (Hit h : hits) {
            if (Ui.in(mx, my, h.x(), h.y(), h.w(), h.h())) {
                h.action().accept(click.button());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    /** Колесо прокручивает ту панель, над которой курсор. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (Ui.in(mouseX, mouseY, px(), py() + 26, pw(), ph() - 32)) {
            scroll[tab] = Math.max(0, Math.min(maxScroll[tab], scroll[tab] - (int) Math.signum(vertical) * ROW * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private static void nextZoom() {
        int i = 0;
        while (i < Config.ZOOMS.length && Config.ZOOMS[i] <= Config.zoom) i++;
        Config.zoom = Config.ZOOMS[i % Config.ZOOMS.length];
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
