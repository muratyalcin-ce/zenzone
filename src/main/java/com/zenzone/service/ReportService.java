package com.zenzone.service;

import com.zenzone.dto.ReportFilter;
import com.zenzone.model.CategorySummary;
import com.zenzone.model.DailyCount;
import com.zenzone.model.UserSummary;
import com.zenzone.repository.ReportRepository;
import com.zenzone.util.TimeUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class ReportService {

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public List<CategorySummary> categorySummary(long userId, ReportFilter filter) {
        DateRange range = normalize(filter);
        return reportRepository.categorySummary(userId, range.from(), range.to());
    }

    public List<DailyCount> dailyCounts(long userId, ReportFilter filter) {
        DateRange range = normalize(filter);
        return reportRepository.dailyCounts(userId, range.from(), range.to());
    }

    public List<UserSummary> adminUserSummary() {
        return reportRepository.adminUserSummary();
    }

    public DateRange normalize(ReportFilter filter) {
        LocalDate today = TimeUtils.today();
        LocalDate from = filter.getFrom() == null ? today.withDayOfMonth(1) : filter.getFrom();
        LocalDate to = filter.getTo() == null ? today.with(TemporalAdjusters.lastDayOfMonth()) : filter.getTo();
        if (from.isAfter(to)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        OffsetDateTime start = TimeUtils.startOfDay(from);
        OffsetDateTime end = TimeUtils.endOfDayExclusive(to);
        return new DateRange(from, to, start, end);
    }

    public record DateRange(LocalDate fromDate, LocalDate toDate,
                            OffsetDateTime from, OffsetDateTime to) {
    }
}
