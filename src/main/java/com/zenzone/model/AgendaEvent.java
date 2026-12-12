package com.zenzone.model;

import java.time.Duration;
import java.time.OffsetDateTime;

public record AgendaEvent(
        long id,
        long userId,
        Long categoryId,
        String categoryName,
        String categoryColor,
        String tagNames,
        String title,
        String description,
        String location,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        String status,
        int priority,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        long reminderCount
) {

    public String statusLabel() {
        return switch (status) {
            case "DONE" -> "Tamamlandı";
            case "CANCELLED" -> "İptal edildi";
            default -> "Planlandı";
        };
    }

    public String statusClass() {
        return switch (status) {
            case "DONE" -> "status-done";
            case "CANCELLED" -> "status-cancelled";
            default -> "status-planned";
        };
    }

    public String priorityLabel() {
        return switch (priority) {
            case 1 -> "Yüksek";
            case 3 -> "Düşük";
            default -> "Orta";
        };
    }

    public String priorityClass() {
        return switch (priority) {
            case 1 -> "priority-high";
            case 3 -> "priority-low";
            default -> "priority-medium";
        };
    }

    public String categoryNameOr() {
        return categoryName == null || categoryName.isBlank() ? "Kategorisiz" : categoryName;
    }

    public String categoryColorOr() {
        return categoryColor == null || categoryColor.isBlank() ? "#94a3b8" : categoryColor;
    }

    public boolean hasTags() {
        return tagNames != null && !tagNames.isBlank();
    }

    public boolean overdue() {
        return "PLANNED".equals(status) && endsAt != null && endsAt.isBefore(OffsetDateTime.now());
    }

    public boolean done() {
        return "DONE".equals(status);
    }

    public boolean cancelled() {
        return "CANCELLED".equals(status);
    }

    public long durationMinutes() {
        if (startsAt == null || endsAt == null) {
            return 0;
        }
        return Math.max(0, Duration.between(startsAt, endsAt).toMinutes());
    }
}
