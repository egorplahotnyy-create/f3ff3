package dev.visualclient;

import dev.visualclient.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import dev.visualclient.gui.AccountScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Кнопки DropAll и ItemScroller на экранах инвентаря и контейнеров. */
public final class ScreenButtons {
    private static long armedUntil;

    /** Shift + зажатая ЛКМ по слотам или колёсико над слотом: быстро переложить стак. */
    private static void scroller(MinecraftClient client, HandledScreen<?> hs) {
        Slot[] last = new Slot[1];
        ScreenEvents.afterRender(hs).register((s, ctx, mx, my, delta) -> {
            long window = GLFW.glfwGetCurrentContext();
            boolean drag = window != 0
                    && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS
                    && (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS);
            Slot slot = drag ? ((HandledScreenAccessor) hs).visualclient$focusedSlot() : null;
            if (slot != null && slot != last[0]) move(client, hs, slot);
            last[0] = slot;
        });
        ScreenMouseEvents.allowMouseScroll(hs).register((s, mouseX, mouseY, horizontal, vertical) -> {
            Slot slot = ((HandledScreenAccessor) hs).visualclient$focusedSlot();
            return !move(client, hs, slot);
        });
    }

    private static boolean move(MinecraftClient client, HandledScreen<?> hs, Slot slot) {
        if (!Module.ITEM_SCROLLER.enabled || slot == null || !slot.hasStack()) return false;
        if (client.player == null || client.interactionManager == null) return false;
        if (!hs.getScreenHandler().getCursorStack().isEmpty()) return false;
        client.interactionManager.clickSlot(hs.getScreenHandler().syncId, slot.id, 0, SlotActionType.QUICK_MOVE, client.player);
        return true;
    }

    public static void onInit(MinecraftClient client, Screen screen, int width, int height) {
        // Чат (T): режим редактирования HUD
        if (screen instanceof net.minecraft.client.gui.screen.ChatScreen) ChatHudEditor.attach(screen);
        // Главное меню и список серверов: кнопка смены офлайн-аккаунта.
        if (screen instanceof TitleScreen) {
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) ->
            {
                TitleBrand.replaceVersion(ctx, s.width, s.height);
            });
        }
        if (screen instanceof TitleScreen || screen instanceof MultiplayerScreen) {
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Switch account"),
                    b -> client.setScreen(new AccountScreen(screen))).dimensions(6, 6, 100, 20).build());
            // Telegram: сразу открывает канал в браузере или приложении
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Telegram"),
                    b -> Util.getOperatingSystem().open("https://t.me/ZikrisClient")).dimensions(110, 6, 70, 20).build());
            return;
        }
        if (!(screen instanceof HandledScreen<?> hs) || screen instanceof CreativeInventoryScreen) return;
        int x = width / 2 + 92, y = height / 2 - 80;
        scroller(client, hs);

        if (screen instanceof InventoryScreen) {
            if (!Module.DROP_ALL.enabled) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Выкинуть всё"), b -> {
                long now = System.currentTimeMillis();
                if (now < armedUntil) {
                    armedUntil = 0;
                    b.setMessage(Text.literal("Выкинуть всё"));
                    ItemMover.dropAll(hs);
                } else {
                    armedUntil = now + 3000;
                    b.setMessage(Text.literal("Ещё раз!"));
                }
            }).dimensions(x, y, 82, 18).build());
        } else if (Module.ITEM_SCROLLER.enabled && ItemMover.isContainer(hs)) {
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Положить всё"),
                    b -> ItemMover.moveToContainer(hs)).dimensions(x, y, 82, 18).build());
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Забрать всё"),
                    b -> ItemMover.takeAll(hs)).dimensions(x, y + 20, 82, 18).build());
        }
    }
}
