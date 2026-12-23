package dev.visualclient.mixin;

import dev.visualclient.TitleBrand;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вместо логотипа Minecraft и надписи Java Edition рисуется «Jude Client». */
@Mixin(LogoDrawer.class)
public abstract class LogoDrawerMixin {
    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IFI)V", at = @At("HEAD"), cancellable = true)
    private void visualclient$logo(DrawContext context, int screenWidth, float alpha, int y, CallbackInfo ci) {
        TitleBrand.drawLogo(context, screenWidth, alpha, y);
        ci.cancel();
    }
}
