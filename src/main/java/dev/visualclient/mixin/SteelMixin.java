package dev.visualclient.mixin;

import dev.visualclient.Steel;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Steel: наводит выстрел из лука и бросок трезубца в момент отпускания. */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class SteelMixin {
    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void visualclient$steelAim(PlayerEntity player, CallbackInfo ci) {
        Steel.beforeRelease(player);
    }

    @Inject(method = "stopUsingItem", at = @At("TAIL"))
    private void visualclient$steelRestore(PlayerEntity player, CallbackInfo ci) {
        Steel.afterRelease();
    }
}
