package io.github.mcnaberius.mcmembership.tools;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Writes when a membership ends the way a person reads it, in the time zone of the server. */
public final class EndTime {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm z", Locale.ENGLISH);

    private EndTime() {
    }

    /**
     * @param end when it ends, or {@code null} for never
     * @param now the time now
     * @return such as {@code until 2 Jan 2027, 12:37 ICT (5 minutes left)}, or {@code permanent}
     */
    public static String describe(Instant end, Instant now) {
        return end == null ? "permanent"
                : "until " + date(end) + (end.isAfter(now) ? " (" + left(Duration.between(now, end)) + " left)" : " (ended)");
    }

    /**
     * @param time a time
     * @return such as {@code 2 Jan 2027, 12:37 ICT}
     */
    public static String date(Instant time) {
        return DATE.format(time.atZone(ZoneId.systemDefault()));
    }

    /** The two largest units. */
    private static String left(Duration left) {
        if (left.toDays() > 0) {
            return units(left.toDays(), "day", left.toHoursPart(), "hour");
        }
        if (left.toHours() > 0) {
            return units(left.toHours(), "hour", left.toMinutesPart(), "minute");
        }
        return left.toMinutes() > 0 ? unit(left.toMinutes(), "minute") : "less than a minute";
    }

    private static String units(long first, String firstUnit, long second, String secondUnit) {
        return unit(first, firstUnit) + (second == 0 ? "" : " " + unit(second, secondUnit));
    }

    private static String unit(long amount, String unit) {
        return amount + " " + unit + (amount == 1 ? "" : "s");
    }
}
