package com.zenzone.model;

import java.time.OffsetDateTime;

public record Reminder(
        long id,
        long eventId,
        String eventTitle,
        OffsetDateTime remindAt,
        String message,
        boolean sent,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
