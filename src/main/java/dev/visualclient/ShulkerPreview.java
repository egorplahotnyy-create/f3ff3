package dev.visualclient;

import dev.visualclient.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

import java.util.List;

/** Наведите на шалкер в инвентаре или сундуке: сверху слева появится его содержимое. */
public final class ShulkerPreview {
    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?> handled)) return;
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                if (!Module.SHULKER.enabled) return;
                Slot slot = ((HandledScreenAccessor) handled).visualclient$focusedSlot();
                if (slot == null || !slot.getStack().getItem().toString().contains("shulker_box")) return;
                ContainerComponent box = slot.getStack().get(DataComponentTypes.CONTAINER);
                if (box == null) return;
                List<ItemStack> items = box.stream().toList();
                var tr = MinecraftClient.getInstance().textRenderer;
                Ui.rrect(ctx, 4, 4, 170, 72, 5, 0xF01A1630);
                Ui.text(ctx, tr, Ui.trim(tr, slot.getStack().getName().getString(), 160), 9, 8, 0xFFFFFFFF);
                for (int i = 0; i < 27; i++) {
                    int x = 8 + (i % 9) * 18, y = 20 + (i / 9) * 18;
                    ctx.fill(x, y, x + 16, y + 16, 0x20FFFFFF);
                    if (i < items.size() && !items.get(i).isEmpty()) {
                        ctx.drawItem(items.get(i), x, y);
                        ctx.drawStackOverlay(tr, items.get(i), x, y);
                    }
                }
            });
        });
    }
}
