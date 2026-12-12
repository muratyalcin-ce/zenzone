package com.zenzone.model;

import java.time.OffsetDateTime;

public record Category(
        long id,
        long userId,
        String name,
        String color,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
