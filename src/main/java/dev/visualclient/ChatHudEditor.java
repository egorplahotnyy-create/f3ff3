package dev.visualclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

/** Редактор HUD прямо в чате (клавиша T): элементы обводятся рамкой и переносятся мышью. */
public final class ChatHudEditor {
    private static Module dragged;
    private static int offsetX, offsetY;
    private static boolean wasDown;

    private ChatHudEditor() {}

    public static void attach(Screen screen) {
        dragged = null;
        wasDown = true; // нажатая при открытии кнопка не должна хватать элемент
        ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(ctx, s, mx, my));
        ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontal, vertical) -> {
            // Ctrl + колесо: размер HUD, Ctrl + Shift + колесо: размер ESP. Обычное колесо листает чат.
            if (Panic.on || vertical == 0 || !key(GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)) return true;
            float step = vertical > 0 ? 0.1f : -0.1f;
            if (key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT)) Config.setEspScale(Config.espScale + step);
            else Config.setHudScale(Config.hudScale + step);
            return false;
        });
        ScreenEvents.remove(screen).register(s -> {
            dragged = null;
            Config.save();
        });
    }

    private static boolean key(int a, int b) {
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && (GLFW.glfwGetKey(w, a) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(w, b) == GLFW.GLFW_PRESS);
    }

    private static int x(Module m, int vw) {
        return Math.max(0, Math.min(m.x, vw - m.width));
    }

    private static int y(Module m, int vh) {
        return Math.max(0, Math.min(m.y, vh - m.height));
    }

    private static void render(DrawContext ctx, Screen screen, int mouseX, int mouseY) {
        if (Panic.on) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float s = Config.hudScale;
        int vw = Hud.vw(screen.width), vh = Hud.vh(screen.height);
        double mx = mouseX / s, my = mouseY / s;

        long window = GLFW.glfwGetCurrentContext();
        boolean down = window != 0 && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown) {
            dragged = null;
            for (Module m : Module.values()) {
                if (!m.movable() || !m.enabled || m.width <= 0) continue;
                if (mx >= x(m, vw) && mx < x(m, vw) + m.width && my >= y(m, vh) && my < y(m, vh) + m.height) {
                    dragged = m;
                    offsetX = (int) mx - x(m, vw);
                    offsetY = (int) my - y(m, vh);
                }
            }
        } else if (down && dragged != null) {
            dragged.x = Math.max(0, Math.min((int) mx - offsetX, vw - dragged.width));
            dragged.y = Math.max(0, Math.min((int) my - offsetY, vh - dragged.height));
        } else if (!down && wasDown && dragged != null) {
            dragged = null;
            Config.save();
        }
        wasDown = down;

        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.scale(s, s);
        for (Module m : Module.values()) {
            if (!m.movable() || !m.enabled || m.width <= 0) continue;
            int x = x(m, vw), y = y(m, vh);
            int col = m == dragged ? 0xFFFFFFFF : Ui.alpha(Config.accent(), 0xB0);
            ctx.fill(x - 1, y - 1, x + m.width + 1, y, col);
            ctx.fill(x - 1, y + m.height, x + m.width + 1, y + m.height + 1, col);
            ctx.fill(x - 1, y - 1, x, y + m.height + 1, col);
            ctx.fill(x + m.width, y - 1, x + m.width + 1, y + m.height + 1, col);
        }
        matrices.popMatrix();
        Ui.ctext(ctx, mc.textRenderer, "HUD: тащите элементы мышью. Ctrl + колесо: размер HUD, Ctrl + Shift + колесо: размер ESP",
                screen.width / 2, 3, 0xFFC8CCDA);
    }
}
