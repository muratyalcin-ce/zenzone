package com.zenzone.model;

import java.time.OffsetDateTime;

public record Tag(
        long id,
        long userId,
        String name,
        String color,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public String colorOr() {
        return color == null || color.isBlank() ? "#64748b" : color;
    }
}
