package dev.visualclient;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

import java.util.HashMap;
import java.util.Map;

/** Мелкие помощники для рисования. */
public final class Ui {
    /** Шрифты меню: Inter (visualclient:ui) и Inter Bold (visualclient:title). */
    private static final String FONT_UI = "visualclient:ui", FONT_TITLE = "visualclient:title";
    private static final Map<String, Text> CACHE = new HashMap<>();

    /** Текст нужным шрифтом. Собирается из JSON-компонента, поэтому не зависит от версии API стилей. */
    private static Text styled(String s, boolean bold) {
        String key = (bold ? "b|" : "r|") + s;
        Text t = CACHE.get(key);
        if (t != null) return t;
        if (CACHE.size() > 600) CACHE.clear();
        try {
            JsonObject o = new JsonObject();
            o.addProperty("text", s);
            o.addProperty("font", bold ? FONT_TITLE : FONT_UI);
            t = TextCodecs.CODEC.parse(JsonOps.INSTANCE, o).result().orElse(null);
        } catch (RuntimeException | LinkageError e) {
            t = null;
        }
        if (t == null) t = Text.literal(s);
        CACHE.put(key, t);
        return t;
    }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color) {
        c.drawTextWithShadow(tr, styled(s, false), x, y, color);
    }

    public static void btext(DrawContext c, TextRenderer tr, String s, int x, int y, int color) {
        c.drawTextWithShadow(tr, styled(s, true), x, y, color);
    }

    public static void ctext(DrawContext c, TextRenderer tr, String s, int cx, int y, int color) {
        c.drawTextWithShadow(tr, styled(s, false), cx - tr.getWidth(styled(s, false)) / 2, y, color);
    }

    public static int tw(TextRenderer tr, String s) {
        return tr.getWidth(styled(s, false));
    }

    public static int btw(TextRenderer tr, String s) {
        return tr.getWidth(styled(s, true));
    }

    /** Обрезает строку по ширине (для шрифта меню). */
    public static String trim(TextRenderer tr, String s, int w) {
        if (tw(tr, s) <= w) return s;
        int n = s.length();
        while (n > 0 && tw(tr, s.substring(0, n) + "…") > w) n--;
        return n <= 0 ? "" : s.substring(0, n) + "…";
    }

    /** Прямоугольник со срезанными углами (без наложения полупрозрачных слоёв). */
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 1, y, x + w - 1, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Скруглённый прямоугольник с радиусом r. Строки не перекрываются, поэтому прозрачность не «плывёт». */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * (double) r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Мягкое свечение вокруг панели. */
    public static void glow(DrawContext c, int x, int y, int w, int h, int r, int color) {
        for (int k = 3; k >= 1; k--) {
            rrect(c, x - k, y - k, w + 2 * k, h + 2 * k, r + k, alpha(color, 0x12));
        }
    }

    public static final int HUD_BLUE = 0xFF5B6CFF;

    /** Панель нового HUD: почти чёрная, скруглённая, с мягкой тенью. */
    public static void panel(DrawContext c, int x, int y, int w, int h) {
        rrect(c, x - 1, y, w + 2, h + 2, 6, 0x30000000);
        rrect(c, x, y, w, h, 5, 0xF2141318);
    }

    /** Маленькая плашка внутри панели (время, клавиша). */
    public static void chip(DrawContext c, TextRenderer tr, String s, int right, int y) {
        int w = tw(tr, s) + 8;
        rrect(c, right - w, y, w, 11, 3, 0xFF1F1E25);
        text(c, tr, s, right - w + 4, y + 1, 0xFF8A8894);
    }

    /** Стеклянная панель: свечение, тёмный фон, блик сверху и градиентная линия снизу. */
    public static void staffPanel(DrawContext c, int x, int y, int w, int h) {
        if (Config.hudStyle == 1) {
            // Плоский стиль: тёмная плашка без свечения, тонкая акцентная линия сверху
            rrect(c, x, y, w, h, 2, 0xD8000000 | 0x0C0C12);
            hline(c, x + 2, y, w - 4, 1, 1f);
            return;
        }
        // Тёмная скруглённая плашка с тонкой рамкой, без свечения
        rrect(c, x - 1, y - 1, w + 2, h + 2, 6, 0x1CFFFFFF);
        rrect(c, x, y, w, h, 5, 0xE00C0E14);
    }

    /** Горизонтальная полоса с градиентом темы. */
    public static void hline(DrawContext c, int x, int y, int w, int h, float a) {
        for (int i = 0; i < w; i += 2) {
            int col = fade(Config.grad(w <= 1 ? 0 : i / (float) w), a);
            c.fill(x + i, y, x + Math.min(i + 2, w), y + h, col);
        }
    }

    /** Полоса со своим градиентом c1 -> c2. */
    public static void hgrad(DrawContext c, int x, int y, int w, int h, int c1, int c2, float a) {
        for (int i = 0; i < w; i += 2) {
            c.fill(x + i, y, x + Math.min(i + 2, w), y + h, fade(mix(c1, c2, w <= 1 ? 0 : i / (float) w), a));
        }
    }

    /** Кольцо (дуга от верха по часовой стрелке) долей frac. */
    public static void ring(DrawContext c, int cx, int cy, int r, float frac, int color, int thick) {
        int steps = Math.max(24, (int) (2 * Math.PI * r * 1.6));
        int n = (int) (steps * Math.max(0f, Math.min(1f, frac)));
        for (int i = 0; i < n; i++) {
            double ang = -Math.PI / 2 + i / (double) steps * Math.PI * 2;
            int px = cx + (int) Math.round(Math.cos(ang) * r) - thick / 2;
            int py = cy + (int) Math.round(Math.sin(ang) * r) - thick / 2;
            c.fill(px, py, px + thick, py + thick, color);
        }
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    /** Умножает альфу цвета на a (0..1). */
    public static int fade(int color, float a) {
        int al = (int) (((color >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
