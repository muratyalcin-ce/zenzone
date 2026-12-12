package com.zenzone.model;

public record DashboardStats(
        long todayCount,
        long weekCount,
        long overdueCount,
        long doneThisMonth
) {
}
