package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Свой донат и ник над головой (видно в F5). */
@Mixin(PlayerEntity.class)
public class DonateTagMixin {
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void visualclient$tag(CallbackInfoReturnable<Text> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Module.NAME_PROTECT.enabled && !Config.npDonate.isEmpty() && (Object) this == mc.player) {
            cir.setReturnValue(Text.literal(Config.npDonate + "§r " + Config.npNick));
        }
    }
}
