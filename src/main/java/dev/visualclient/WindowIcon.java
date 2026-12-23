package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Иконка окна игры (и панели задач): своя «J» вместо ванильной травы.
 * Ставится в первые тики и повторяется позже: другие моды и перезагрузка ресурсов могут её сбросить.
 */
public final class WindowIcon {
    private static final int[] SIZES = {16, 32, 48, 64, 128, 256};
    private static int ticks;

    public static void tick(MinecraftClient mc) {
        ticks++;
        if (ticks == 1 || ticks == 40 || ticks == 200) apply(mc);
    }

    private static void apply(MinecraftClient mc) {
        // На macOS иконку окна GLFW не поддерживает (иконка берётся из приложения).
        if (System.getProperty("os.name", "").toLowerCase().contains("mac")) return;
        long handle = mc.getWindow().getHandle();
        if (handle == 0) return;

        List<ByteBuffer> pixels = new ArrayList<>();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            GLFWImage.Buffer images = GLFWImage.malloc(SIZES.length, stack);
            int n = 0;
            for (int size : SIZES) {
                ByteBuffer data = load("/assets/visualclient/icons/icon_" + size + ".png", size);
                if (data == null) continue;
                pixels.add(data);
                images.position(n++);
                images.width(size).height(size).pixels(data);
            }
            if (n > 0) {
                images.position(0).limit(n);
                GLFW.glfwSetWindowIcon(handle, images);
            }
        } catch (Throwable t) {
            VisualClient.LOGGER.warn("Не удалось поставить иконку окна", t);
        } finally {
            for (ByteBuffer b : pixels) STBImage.stbi_image_free(b);
        }
    }

    private static ByteBuffer load(String path, int expected) {
        try (InputStream in = WindowIcon.class.getResourceAsStream(path)) {
            if (in == null) return null;
            byte[] bytes = in.readAllBytes();
            ByteBuffer raw = MemoryUtil.memAlloc(bytes.length);
            try {
                raw.put(bytes).flip();
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    var w = stack.mallocInt(1);
                    var h = stack.mallocInt(1);
                    var c = stack.mallocInt(1);
                    ByteBuffer img = STBImage.stbi_load_from_memory(raw, w, h, c, 4);
                    if (img == null || w.get(0) != expected || h.get(0) != expected) {
                        if (img != null) STBImage.stbi_image_free(img);
                        return null;
                    }
                    return img;
                }
            } finally {
                MemoryUtil.memFree(raw);
            }
        } catch (Exception e) {
            return null;
        }
    }
}
