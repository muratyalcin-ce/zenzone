package com.zenzone.model;

import java.time.OffsetDateTime;
import java.util.Locale;

public record AppUser(
        long id,
        String username,
        String email,
        String passwordHash,
        String fullName,
        String roleName,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public boolean isAdmin() {
        return "ADMIN".equals(roleName);
    }

    public String roleLabel() {
        return isAdmin() ? "Yönetici" : "Kullanıcı";
    }

    public String initials() {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }
}
