package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.regex.Pattern;

/** NameProtect: на экране свой ник и ники друзей заменяются. Другие игроки ничего не замечают. */
@Mixin(TextVisitFactory.class)
public class NameProtectMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String visualclient$hide(String text) {
        if (!Module.NAME_PROTECT.enabled) return text;
        String me = MinecraftClient.getInstance().getSession().getUsername();
        text = visualclient$replace(text, me, Config.npNick);
        for (String friend : Config.whitelist()) text = visualclient$replace(text, friend, "Friend");
        return text;
    }

    private static String visualclient$replace(String text, String nick, String with) {
        if (!text.toLowerCase().contains(nick.toLowerCase())) return text;
        // Только целое слово, чтобы короткий ник не менял части других слов
        return Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(nick) + "(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE)
                .matcher(text).replaceAll(with);
    }
}
