package dev.visualclient;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/** Срок подписки для элемента HUD «Telegram». Дата окончания задаётся командой .sub. */
public final class Subscription {
    public static String left() {
        if (Config.subEnd.isEmpty()) return "не задана (.sub)";
        try {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(Config.subEnd));
            return days > 0 ? days + " дн." : "закончилась";
        } catch (DateTimeParseException e) {
            return "не задана (.sub)";
        }
    }

    /** Принимает число дней или дату ГГГГ-ММ-ДД. false, если разобрать не удалось. */
    public static boolean set(String value) {
        try {
            LocalDate end = value.matches("\\d{1,5}")
                    ? LocalDate.now().plusDays(Integer.parseInt(value))
                    : LocalDate.parse(value);
            Config.subEnd = end.toString();
            Config.save();
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
