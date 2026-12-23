package dev.visualclient.mixin;

import dev.visualclient.MenuBackground;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.RotatingCubeMapRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Заменяет вращающуюся панораму главного меню (и других экранов вне мира) на нашу картинку. */
@Mixin(RotatingCubeMapRenderer.class)
public abstract class PanoramaMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void visualclient$menuBackground(DrawContext context, int width, int height, boolean rotate, CallbackInfo ci) {
        MenuBackground.draw(context, width, height);
        ci.cancel();
    }
}
