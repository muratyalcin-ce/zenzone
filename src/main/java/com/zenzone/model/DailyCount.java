package com.zenzone.model;

import java.time.LocalDate;

public record DailyCount(LocalDate day, long eventCount) {

    public long percent(long max) {
        return max <= 0 ? 0 : Math.round(eventCount * 100.0 / max);
    }
}
