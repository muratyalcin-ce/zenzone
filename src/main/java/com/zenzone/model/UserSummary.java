package com.zenzone.model;

import java.time.OffsetDateTime;

public record UserSummary(
        long userId,
        String username,
        String fullName,
        String roleName,
        boolean active,
        long eventCount,
        long categoryCount,
        OffsetDateTime lastEventAt
) {
    public String roleLabel() {
        return "ADMIN".equals(roleName) ? "Yönetici" : "Kullanıcı";
    }
}
