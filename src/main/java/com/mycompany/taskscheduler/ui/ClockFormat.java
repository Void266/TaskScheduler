package com.mycompany.taskscheduler.ui;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Locale;

/** Shared display and input formats for the user's selected clock style. */
final class ClockFormat {
    private static final DateTimeFormatter TWELVE_HOUR = new DateTimeFormatterBuilder()
            .parseCaseInsensitive().appendPattern("h:mm a").toFormatter(Locale.ENGLISH);
    private static final DateTimeFormatter TWENTY_FOUR_HOUR = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private ClockFormat() {}

    static DateTimeFormatter formatter(boolean twentyFourHour) {
        return twentyFourHour ? TWENTY_FOUR_HOUR : TWELVE_HOUR;
    }

    static String format(LocalTime time, boolean twentyFourHour) {
        return time.format(formatter(twentyFourHour));
    }

    static LocalTime parse(String value, boolean twentyFourHour) {
        return LocalTime.parse(value.strip(), formatter(twentyFourHour));
    }

    static String example(boolean twentyFourHour) {
        return twentyFourHour ? "HH:mm (e.g. 16:30)" : "h:mm AM/PM (e.g. 4:30 PM)";
    }
}
