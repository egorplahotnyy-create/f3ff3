package dev.visualclient.gui;

import dev.visualclient.MenuBackground;
import dev.visualclient.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Главное меню Jude Client Premium: тёмное стекло по центру поверх фона. */
public class JudeTitleScreen extends Screen {
    public static final String TITLE = "Jude Client Premium";
    private static final int BLUE = 0xFF4F8DFF, BLUE_HOT = 0xFF6FA2FF, GLASS = 0x66101018, GLASS_HOT = 0x99202030;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFA9ABB8, LINK = 0xFF7FB6FF;

    private record Btn(String label, int x, int y, int w, int h, boolean primary, Runnable run) { }

    private final List<Btn> btns = new ArrayList<>();

    public JudeTitleScreen() {
        super(Text.literal(TITLE));
    }

    @Override
    protected void init() {
        btns.clear();
        MinecraftClient mc = client;
        int cx = width / 2, w = 170, gap = 6;
        int y = Math.max(height / 2 - 6, 70);
        btns.add(new Btn("Одиночная", cx - w - gap / 2, y, w, 22, false, () -> mc.setScreen(new SelectWorldScreen(this))));
        btns.add(new Btn("Мультиплеер", cx + gap / 2, y, w, 22, true, () -> mc.setScreen(new MultiplayerScreen(this))));
        int fw = w * 2 + gap;
        btns.add(new Btn("Сменить аккаунт", cx - fw / 2, y + 28, fw, 22, false, () -> mc.setScreen(new AccountScreen(this))));
        btns.add(new Btn("Покинуть игру", cx - fw / 2, y + 56, fw, 22, false, mc::scheduleStop));
        btns.add(new Btn("Опции", cx - fw / 2, y + 86, w, 16, false, () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        btns.add(new Btn("Telegram", cx + gap / 2, y + 86, w, 16, false, () -> Util.getOperatingSystem().open("https://t.me/ZikrisClient")));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        MenuBackground.draw(ctx, width, height);
        ctx.fill(0, 0, width, height, 0xAA05060C);
        // Виньетка: затемнение к краям и вниз
        ctx.fillGradient(0, height / 2, width, height, 0x00000000, 0xCC000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        int cx = width / 2, top = Math.max(height / 2 - 6, 70);

        // Значок клиента
        Ui.rrect(ctx, cx - 9, top - 112, 18, 18, 5, 0x33FFFFFF);
        Ui.btext(ctx, textRenderer, "J", cx - Ui.btw(textRenderer, "J") / 2, top - 107, WHITE);

        // Ник игрока в плашке
        String nick = client.getSession().getUsername();
        int pw = Ui.tw(textRenderer, nick) + 30;
        Ui.rrect(ctx, cx - pw / 2, top - 84, pw, 16, 8, 0x55101018);
        Ui.rrect(ctx, cx - pw / 2 + 3, top - 81, 10, 10, 5, BLUE);
        Ui.btext(ctx, textRenderer, nick.substring(0, 1).toUpperCase(), cx - pw / 2 + 5, top - 79, WHITE);
        Ui.text(ctx, textRenderer, nick, cx - pw / 2 + 17, top - 80, LINK);

        // Заголовок
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx, top - 58);
        m.scale(1.7f, 1.7f);
        Ui.btext(ctx, textRenderer, "Приветствуем вас в", -Ui.btw(textRenderer, "Приветствуем вас в") / 2, 0, WHITE);
        Ui.btext(ctx, textRenderer, TITLE, -Ui.btw(textRenderer, TITLE) / 2, 12, WHITE);
        m.popMatrix();
        String sub = LocalDate.now().getMonthValue() == 12 ? "Скоро новый год! Вы готовы?" : "Рады видеть вас снова!";
        Ui.ctext(ctx, textRenderer, sub, cx, top - 16, GREY);

        // Кнопки
        for (Btn b : btns) {
            boolean hot = Ui.in(mx, my, b.x, b.y, b.w, b.h);
            boolean link = b.h < 20;
            if (!link) {
                Ui.rrect(ctx, b.x, b.y, b.w, b.h, 5, b.primary ? (hot ? BLUE_HOT : BLUE) : hot ? GLASS_HOT : GLASS);
                Ui.rrect(ctx, b.x + 1, b.y + 1, b.w - 2, 1, 0, b.primary ? 0x55FFFFFF : 0x22FFFFFF);
            }
            int col = link ? (hot ? WHITE : GREY) : WHITE;
            Ui.ctext(ctx, textRenderer, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, col);
        }

        // Юридическая строка
        Ui.ctext(ctx, textRenderer, "Продукты Jude Client не связаны с Mojang.", cx, height - 36, 0xFF7C7F8E);
        Ui.ctext(ctx, textRenderer, "Запуская игру, вы автоматически соглашаетесь с нашей", cx, height - 26, 0xFF7C7F8E);
        Ui.ctext(ctx, textRenderer, "Политикой приватности и Условиями пользования", cx, height - 16, 0xFF7C7F8E);
        Ui.text(ctx, textRenderer, "Copyright Mojang AB. Do not distribute!", 4, height - 10, 0x66FFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Btn b : btns) {
                if (Ui.in(click.x(), click.y(), b.x, b.y, b.w, b.h)) {
                    b.run.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
