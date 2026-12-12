package com.zenzone.util;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component("fmt")
public class TemplateFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM", new Locale("tr", "TR"));
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter DAY_NAME = DateTimeFormatter.ofPattern("EEEE", new Locale("tr", "TR"));

    public String date(OffsetDateTime value) {
        return value == null ? "" : DATE.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }

    public String shortDate(OffsetDateTime value) {
        return value == null ? "" : SHORT_DATE.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String time(OffsetDateTime value) {
        return value == null ? "" : TIME.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String dateTime(OffsetDateTime value) {
        return value == null ? "" : DATE_TIME.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String dayName(OffsetDateTime value) {
        return value == null ? "" : DAY_NAME.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String input(OffsetDateTime value) {
        return value == null ? "" : INPUT.format(value.atZoneSameInstant(TimeUtils.ZONE));
    }

    public String input(LocalDateTime value) {
        return value == null ? "" : INPUT.format(value);
    }

    public String duration(long minutes) {
        if (minutes <= 0) {
            return "0 dk";
        }
        long hours = minutes / 60;
        long remaining = minutes % 60;
        if (hours == 0) {
            return remaining + " dk";
        }
        if (remaining == 0) {
            return hours + " sa";
        }
        return hours + " sa " + remaining + " dk";
    }
}
