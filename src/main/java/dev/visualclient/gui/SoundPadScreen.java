package dev.visualclient.gui;

import dev.visualclient.SoundPad;
import dev.visualclient.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** Панель SoundPad: сетка кнопок со звуками. Клик играет звук. */
public class SoundPadScreen extends Screen {
    private static final int ACCENT = 0xFF4F6BF0, GREY = 0xFF9A9CAC, WHITE = 0xFFFFFFFF;
    private record Hit(int x, int y, int w, int h, Runnable run) { }

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private List<SoundPad.Item> items = new ArrayList<>();
    private int scroll, maxScroll;

    public SoundPadScreen(Screen parent) {
        super(Text.literal("SoundPad"));
        this.parent = parent;
    }

    private int pw() { return Math.min(400, width - 12); }
    private int ph() { return Math.min(240, height - 24); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }

    @Override
    protected void init() {
        items = SoundPad.items();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        ctx.fill(0, 0, width, height, 0x70000000);
        int x0 = px(), y0 = py(), pw = pw(), ph = ph();
        Ui.rrect(ctx, x0 - 1, y0 - 1, pw + 2, ph + 2, 8, 0x26FFFFFF);
        Ui.rrect(ctx, x0, y0, pw, ph, 7, 0xF2101218);
        Ui.btext(ctx, textRenderer, "SoundPad", x0 + 10, y0 + 9, WHITE);

        small(ctx, mx, my, x0 + pw - 10 - 120, y0 + 6, 56, "Стоп", SoundPad::stopAll);
        small(ctx, mx, my, x0 + pw - 10 - 60, y0 + 6, 60, "Папка", () -> Util.getOperatingSystem().open(SoundPad.dir().toFile()));

        int top = y0 + 28, bottom = y0 + ph - 20, cols = 4, gap = 5;
        int bw = (pw - 20 - gap * (cols - 1)) / cols, bh = 20;
        ctx.enableScissor(x0, top, x0 + pw, bottom);
        int rows = (items.size() + cols - 1) / cols;
        for (int i = 0; i < items.size(); i++) {
            int bx = x0 + 10 + (i % cols) * (bw + gap), by = top - scroll + (i / cols) * (bh + gap);
            SoundPad.Item it = items.get(i);
            boolean hot = Ui.in(mx, my, bx, by, bw, bh) && my >= top && my < bottom;
            Ui.rrect(ctx, bx, by, bw, bh, 5, hot ? 0xFF262A38 : 0xFF181B25);
            if (it.file() != null) ctx.fill(bx + 6, by, bx + bw - 6, by + 1, Ui.alpha(ACCENT, 0xC0));
            Ui.ctext(ctx, textRenderer, Ui.trim(textRenderer, it.label(), bw - 8), bx + bw / 2, by + 6, hot ? WHITE : 0xFFD0D2DE);
            if (by + bh > top && by < bottom) hits.add(new Hit(bx, Math.max(by, top), bw, Math.min(by + bh, bottom) - Math.max(by, top), () -> SoundPad.play(it)));
        }
        ctx.disableScissor();
        maxScroll = Math.max(0, rows * (bh + gap) - (bottom - top));
        scroll = Math.min(scroll, maxScroll);

        Ui.ctext(ctx, textRenderer, "Свои звуки: положите .wav в папку (кнопка Папка). Зелёная линия сверху: ваш файл",
                width / 2, y0 + ph - 13, GREY);
    }

    private void small(DrawContext ctx, int mx, int my, int x, int y, int w, String label, Runnable run) {
        boolean hot = Ui.in(mx, my, x, y, w, 14);
        Ui.rrect(ctx, x, y, w, 14, 4, hot ? Ui.alpha(ACCENT, 0x90) : Ui.alpha(ACCENT, 0x50));
        Ui.ctext(ctx, textRenderer, label, x + w / 2, y + 3, WHITE);
        hits.add(new Hit(x, y, w, 14, run));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Hit h : hits) {
                if (Ui.in(click.x(), click.y(), h.x(), h.y(), h.w(), h.h())) {
                    h.run().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(vertical) * 24));
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
