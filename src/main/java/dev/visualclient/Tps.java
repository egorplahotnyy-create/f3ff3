package dev.visualclient;

/** Оценка TPS сервера по интервалу между пакетами времени (сервер шлёт их раз в 20 тиков). */
public final class Tps {
    private static long last;
    private static float tps = 20f;

    public static void onTimePacket() {
        long now = System.nanoTime();
        if (last != 0) {
            float sec = (now - last) / 1.0e9f;
            if (sec > 10f) tps = 20f; // смена сервера или пауза
            else if (sec > 0.5f) tps = Math.min(20f, 20f / sec);
        }
        last = now;
    }

    public static float get() {
        return tps;
    }
}
