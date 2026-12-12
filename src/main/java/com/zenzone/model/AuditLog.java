package com.zenzone.model;

import java.time.OffsetDateTime;

public record AuditLog(
        long id,
        String tableName,
        String operation,
        long recordId,
        OffsetDateTime changedAt,
        String oldValues,
        String newValues
) {

    public String operationLabel() {
        return switch (operation) {
            case "I" -> "Ekleme";
            case "U" -> "Güncelleme";
            case "D" -> "Silme";
            default -> operation;
        };
    }

    public String operationClass() {
        return switch (operation) {
            case "I" -> "audit-insert";
            case "U" -> "audit-update";
            case "D" -> "audit-delete";
            default -> "";
        };
    }

    public String tableLabel() {
        return switch (tableName) {
            case "app_user" -> "Kullanıcı";
            case "category" -> "Kategori";
            case "agenda_event" -> "Etkinlik";
            case "reminder" -> "Hatırlatma";
            case "tag" -> "Etiket";
            default -> tableName;
        };
    }
}
