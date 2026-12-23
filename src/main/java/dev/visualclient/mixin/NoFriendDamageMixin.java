package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NoFriendDamage: отменяет удар по игрокам из белого списка (.wl). */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class NoFriendDamageMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$noFriendDamage(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!Module.NO_FRIEND_DAMAGE.enabled || !(target instanceof PlayerEntity)) return;
        if (Config.isWhitelisted(target.getName().getString())) ci.cancel();
    }
}
