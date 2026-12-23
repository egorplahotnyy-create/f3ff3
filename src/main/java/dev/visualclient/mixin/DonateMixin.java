package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Свой донат и ник в табе: настоящий префикс заменяется целиком. */
@Mixin(PlayerListHud.class)
public class DonateMixin {
    @Inject(method = "getPlayerName", at = @At("HEAD"), cancellable = true)
    private void visualclient$tab(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        String me = MinecraftClient.getInstance().getSession().getUsername();
        if (Module.NAME_PROTECT.enabled && !Config.npDonate.isEmpty() && entry.getProfile().name().equalsIgnoreCase(me)) {
            cir.setReturnValue(Text.literal(Config.npDonate + "§r " + Config.npNick));
        }
    }
}
