package dev.visualclient.mixin;

import dev.visualclient.gui.JudeTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Вместо ванильного главного меню открывается меню Jude Client Premium. */
@Mixin(MinecraftClient.class)
public abstract class TitleRedirectMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen visualclient$title(Screen screen) {
        return screen != null && screen.getClass() == TitleScreen.class ? new JudeTitleScreen() : screen;
    }
}
