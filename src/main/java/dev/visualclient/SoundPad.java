package dev.visualclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/** SoundPad: кнопки со звуками игры и своими .wav из папки JudeClient/soundpad. Звук слышите только вы. */
public final class SoundPad {
    /** Название кнопки, id звука Minecraft (file == null) или файл. */
    public record Item(String label, String id, Path file) { }

    private static final String[][] BUILTIN = {
            {"Колокол", "block.bell.use"}, {"Опыт", "entity.experience_orb.pickup"}, {"Тотем", "item.totem.use"},
            {"Гром", "entity.lightning_bolt.thunder"}, {"Крипер", "entity.creeper.primed"}, {"Взрыв", "entity.generic.explode"},
            {"Да", "entity.villager.yes"}, {"Нет", "entity.villager.no"}, {"Уровень", "entity.player.levelup"},
            {"Дракон", "entity.ender_dragon.growl"}, {"Визер", "entity.wither.spawn"}, {"Эндермен", "entity.enderman.scream"},
            {"Пинг", "block.note_block.pling"}, {"Наковальня", "block.anvil.land"}, {"Достижение", "ui.toast.challenge_complete"},
    };
    private static final List<Clip> ACTIVE = new CopyOnWriteArrayList<>();

    private SoundPad() {}

    public static Path dir() {
        Path d = FabricLoader.getInstance().getGameDir().resolve("JudeClient").resolve("soundpad");
        try {
            Files.createDirectories(d);
        } catch (IOException ignored) {
        }
        return d;
    }

    public static List<Item> items() {
        List<Item> list = new ArrayList<>();
        for (String[] b : BUILTIN) list.add(new Item(b[0], b[1], null));
        try (Stream<Path> s = Files.list(dir())) {
            s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav")).sorted().forEach(p -> {
                String n = p.getFileName().toString();
                list.add(new Item(n.substring(0, n.length() - 4), null, p));
            });
        } catch (IOException ignored) {
        }
        return list;
    }

    public static void play(Item item) {
        if (item.file() == null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvent.of(Identifier.of("minecraft", item.id())), 1.0f));
            return;
        }
        Thread t = new Thread(() -> {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(item.file().toFile())) {
                Clip clip = AudioSystem.getClip();
                clip.open(in);
                ACTIVE.add(clip);
                clip.addLineListener(e -> {
                    if (e.getType() == LineEvent.Type.STOP) {
                        ACTIVE.remove(clip);
                        clip.close();
                    }
                });
                clip.start();
            } catch (Exception ignored) {
                // неподдерживаемый формат: нужен обычный .wav (PCM)
            }
        }, "visualclient-soundpad");
        t.setDaemon(true);
        t.start();
    }

    public static void stopAll() {
        for (Clip c : ACTIVE) c.stop();
    }
}
