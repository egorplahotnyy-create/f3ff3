package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Верхняя панель: значок клиента, ник, сервер, FPS и пинг. */
public final class HudBar {
    private static final int WHITE = 0xFFE8E8F0;

    public static void render(DrawContext ctx, MinecraftClient mc, Module m, int x, int y) {
        PlayerListEntry pe = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        String[] parts = {
                mc.player.getName().getString(),
                Hud.serverAddress(mc),
                mc.getCurrentFps() + " FPS",
                (pe == null ? 0 : pe.getLatency()) + "ms"
        };
        int w = 26;
        for (String s : parts) w += Ui.tw(mc.textRenderer, s) + 24;
        m.width = w;
        m.height = 19;
        Ui.panel(ctx, x, y, m.width, m.height);
        Ui.btext(ctx, mc.textRenderer, Brand.tag(), x + 8, y + 5, Ui.HUD_BLUE);
        int cx = x + 26;
        for (String s : parts) {
            ctx.fill(cx, y + 4, cx + 1, y + 15, 0x18FFFFFF);
            Ui.rrect(ctx, cx + 7, y + 7, 5, 5, 2, Ui.HUD_BLUE);
            Ui.text(ctx, mc.textRenderer, s, cx + 16, y + 5, WHITE);
            cx += Ui.tw(mc.textRenderer, s) + 24;
        }
    }
}
