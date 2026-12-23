package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Логотип и подписи главного меню: «Jude Client» вместо Minecraft. */
public final class TitleBrand {
    private TitleBrand() {}

    /** Большой логотип с объёмной тенью. y: верхний край, как у ванильного логотипа. */
    public static void drawLogo(DrawContext ctx, int screenW, float alpha, int y) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255))) << 24;
        Text jude = Text.literal("JUDE ").formatted(Formatting.BOLD);
        Text client = Text.literal("CLIENT").formatted(Formatting.BOLD);
        int w = tr.getWidth(jude) + tr.getWidth(client);
        float s = Math.min(5f, screenW * 0.62f / w);
        float x = (screenW - w * s) / 2f;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(s, s);
        int jw = tr.getWidth(jude);
        int[] depth = {0x1B1826, 0x4A4657, 0x6F6A7C};
        for (int i = 0; i < depth.length; i++) {
            int dy = depth.length - i;
            ctx.drawText(tr, jude, 0, dy, a | depth[i], false);
            ctx.drawText(tr, client, jw, dy, a | depth[i], false);
        }
        ctx.drawText(tr, jude, 0, 0, a | 0xE8E4EF, false);
        ctx.drawText(tr, client, jw, 0, a | (Config.accent() & 0xFFFFFF), false);
        m.popMatrix();

        // Подпись под логотипом (вместо Java Edition)
        Text edition = Text.literal("CLIENT EDITION").formatted(Formatting.BOLD);
        int ew = tr.getWidth(edition);
        m.pushMatrix();
        m.translate(screenW / 2f, y + 9 * s + 6);
        m.scale(1.4f, 1.4f);
        ctx.drawText(tr, edition, -ew / 2, 0, a | 0xFFC83D, true);
        m.popMatrix();
    }

    /** Перекрывает ванильную надпись «Minecraft x.y.z» слева внизу куском фона и пишет свою. */
    public static void replaceVersion(DrawContext ctx, int w, int h) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        ctx.enableScissor(0, h - 13, Math.min(w / 2, 260), h);
        MenuBackground.draw(ctx, w, h);
        ctx.disableScissor();
        ctx.drawTextWithShadow(tr, "Jude Client 1.21.11", 2, h - 10, 0xFFFFFFFF);
    }
}
