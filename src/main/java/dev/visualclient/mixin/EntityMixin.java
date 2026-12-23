package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Noweb: вы не замедляетесь в паутине (то же относится к ягодным кустам и снегу-порошку).
 * FriendGlow: игроки из списка друзей получают зелёный контур (виден вместе с бронёй).
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$noWeb(CallbackInfo ci) {
        if (Module.NO_WEB.enabled && (Object) this instanceof ClientPlayerEntity) ci.cancel();
    }

    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$friendGlow(CallbackInfoReturnable<Boolean> cir) {
        if (visualclient$isFriend()) cir.setReturnValue(true);
    }

    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$friendColor(CallbackInfoReturnable<Integer> cir) {
        if (visualclient$isFriend()) cir.setReturnValue(0x55E080);
    }

    @Unique
    private boolean visualclient$isFriend() {
        if (!Module.FRIEND_GLOW.enabled) return false;
        if (!((Object) this instanceof AbstractClientPlayerEntity p)) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || p == mc.player) return false;
        return Config.isWhitelisted(p.getName().getString());
    }
}
