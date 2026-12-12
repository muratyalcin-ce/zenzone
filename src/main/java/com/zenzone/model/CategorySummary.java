package com.zenzone.model;

public record CategorySummary(
        String categoryName,
        String categoryColor,
        long eventCount,
        long doneCount,
        long totalMinutes
) {
    public long completionPercent() {
        return eventCount == 0 ? 0 : Math.round(doneCount * 100.0 / eventCount);
    }
}
