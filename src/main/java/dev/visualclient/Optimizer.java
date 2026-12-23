package dev.visualclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Умный оптимайзер: держит выбранный FPS, снижая графику по ступеням и возвращая её, когда есть запас.
 * Ваши настройки записаны в файл и восстанавливаются даже после вылета игры.
 */
public final class Optimizer {
    private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("visualclient-optimizer.properties");
    private static final int MAX_LEVEL = 4;

    /** Текущая ступень: 0 = ваши настройки. */
    public static int level;
    private static Properties original;
    private static boolean checked, background;
    private static int ticks, low, high;

    public static void tick(MinecraftClient mc) {
        if (mc.options == null) return;
        if (!checked) {
            checked = true;
            loadBackup();
            if (original != null) restore(mc.options); // прошлый раз игра закрылась с урезанной графикой
        }
        // С FastMode настройки общие, поэтому одновременно они не работают.
        if (!Module.OPTIMIZER.enabled || Module.FAST_MODE.enabled) {
            if (original != null) restore(mc.options);
            return;
        }
        if (original == null) save(mc.options);

        // Окно свёрнуто или не в фокусе: 30 FPS, чтобы не греть компьютер.
        boolean away = !mc.isWindowFocused();
        if (away != background) {
            background = away;
            mc.options.getMaxFps().setValue(away ? 30 : number("maxFps"));
        }
        if (away || mc.world == null || mc.currentScreen != null || ++ticks % 20 != 0) return;

        int target = Math.min(Config.optimizerFps, number("maxFps"));
        int fps = mc.getCurrentFps();
        low = fps < target * 0.85 ? low + 1 : 0;
        high = fps >= target * 0.97 ? high + 1 : 0;
        // Вниз после 5 секунд просадки, вверх только после 30 секунд стабильности.
        if (low >= 5 && level < MAX_LEVEL) apply(mc.options, level + 1);
        else if (high >= 30 && level > 0) apply(mc.options, level - 1);
    }

    private static void apply(GameOptions o, int next) {
        level = next;
        low = high = 0;
        CloudRenderMode clouds = CloudRenderMode.valueOf(original.getProperty("clouds"));
        ParticlesMode particles = ParticlesMode.valueOf(original.getProperty("particles"));
        int view = number("view");
        double entities = Double.parseDouble(original.getProperty("entities"));

        o.getCloudRenderMode().setValue(level >= 1 ? CloudRenderMode.OFF : clouds);
        o.getEntityShadows().setValue(level < 1 && Boolean.parseBoolean(original.getProperty("shadows")));
        o.getBiomeBlendRadius().setValue(level >= 2 ? 0 : number("blend"));
        o.getParticles().setValue(level >= 4 ? ParticlesMode.MINIMAL
                : level >= 2 && particles == ParticlesMode.ALL ? ParticlesMode.DECREASED : particles);
        o.getViewDistance().setValue(level >= 4 ? Math.min(view, 6) : level >= 3 ? Math.min(view, 10) : view);
        o.getEntityDistanceScaling().setValue(level >= 4 ? 0.5 : level >= 3 ? Math.min(entities, 0.75) : entities);
    }

    private static int number(String key) {
        return Integer.parseInt(original.getProperty(key));
    }

    private static void save(GameOptions o) {
        original = new Properties();
        original.setProperty("clouds", o.getCloudRenderMode().getValue().name());
        original.setProperty("particles", o.getParticles().getValue().name());
        original.setProperty("shadows", String.valueOf(o.getEntityShadows().getValue()));
        original.setProperty("blend", String.valueOf(o.getBiomeBlendRadius().getValue()));
        original.setProperty("view", String.valueOf(o.getViewDistance().getValue()));
        original.setProperty("entities", String.valueOf(o.getEntityDistanceScaling().getValue()));
        original.setProperty("maxFps", String.valueOf(o.getMaxFps().getValue()));
        try (var out = Files.newBufferedWriter(BACKUP)) {
            original.store(out, "Jude Client Optimizer");
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось сохранить настройки графики", e);
        }
    }

    private static void loadBackup() {
        if (!Files.exists(BACKUP)) return;
        try (var in = Files.newBufferedReader(BACKUP)) {
            Properties p = new Properties();
            p.load(in);
            if (p.size() >= 7) original = p;
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось прочитать настройки графики", e);
        }
    }

    private static void restore(GameOptions o) {
        try {
            apply(o, 0);
            o.getMaxFps().setValue(number("maxFps"));
        } catch (RuntimeException e) {
            VisualClient.LOGGER.warn("Не удалось вернуть настройки графики", e);
        }
        original = null;
        level = 0;
        background = false;
        try {
            Files.deleteIfExists(BACKUP);
        } catch (IOException e) {
            VisualClient.LOGGER.warn("Не удалось удалить файл настроек", e);
        }
    }
}
