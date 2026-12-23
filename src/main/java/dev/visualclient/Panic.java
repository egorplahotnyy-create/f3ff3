package dev.visualclient;

import java.util.EnumMap;
import java.util.Map;

/**
 * .soft: выключает все функции и снимает бинды. Работает только команда .back.
 * .back: возвращает всё, как было до .soft (включённые функции и клавиши). Настройки на диске не меняются.
 */
public final class Panic {
    public static boolean on;

    private static final Map<Module, Boolean> SAVED_ENABLED = new EnumMap<>(Module.class);
    private static final Map<Module, Integer> SAVED_KEYS = new EnumMap<>(Module.class);

    public static void run() {
        if (on) return;
        if (Disco.isDancing(net.minecraft.client.MinecraftClient.getInstance().getSession().getUsername())) Disco.toggle();
        Config.save();
        SAVED_ENABLED.clear();
        SAVED_KEYS.clear();
        for (Module m : Module.values()) {
            SAVED_ENABLED.put(m, m.enabled);
            SAVED_KEYS.put(m, m.key);
        }
        on = true;
        for (Module m : Module.values()) {
            m.enabled = false;
            m.key = -1;
        }
    }

    /** Возвращает true, если что-то было восстановлено. */
    public static boolean restore() {
        if (!on) return false;
        for (Module m : Module.values()) {
            m.enabled = SAVED_ENABLED.getOrDefault(m, m.enabled);
            m.key = SAVED_KEYS.getOrDefault(m, m.key);
        }
        SAVED_ENABLED.clear();
        SAVED_KEYS.clear();
        on = false;
        return true;
    }
}
