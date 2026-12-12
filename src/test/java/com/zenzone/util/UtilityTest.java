package com.zenzone.util;

import com.zenzone.model.DailyCount;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UtilityTest {

    @Test
    void durationIsFormattedInTurkish() {
        TemplateFormat fmt = new TemplateFormat();

        assertThat(fmt.duration(0)).isEqualTo("0 dk");
        assertThat(fmt.duration(45)).isEqualTo("45 dk");
        assertThat(fmt.duration(60)).isEqualTo("1 sa");
        assertThat(fmt.duration(90)).isEqualTo("1 sa 30 dk");
    }

    @Test
    void dailyCountPercentIsCalculatedSafely() {
        DailyCount count = new DailyCount(LocalDate.of(2026, 12, 6), 5);

        assertThat(count.percent(10)).isEqualTo(50);
        assertThat(count.percent(0)).isZero();
    }

    @Test
    void localDateTimeRoundTripsInIstanbulZone() {
        LocalDateTime local = LocalDateTime.of(2026, 12, 6, 9, 30);

        var offset = TimeUtils.toOffset(local);

        assertThat(offset.getOffset().getTotalSeconds()).isEqualTo(3 * 60 * 60);
        assertThat(TimeUtils.toLocal(offset)).isEqualTo(local);
    }
}
