package com.zenzone.util;

import org.springframework.dao.DataAccessException;

public final class DbErrors {

    private DbErrors() {
    }

    /**
     * PostgreSQL RAISE EXCEPTION mesajlarını kullanıcıya gösterilebilir hale getirir.
     */
    public static String message(DataAccessException exception) {
        Throwable cause = exception.getMostSpecificCause();
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            return "Veritabanı işlemi tamamlanamadı.";
        }

        String firstLine = message.lines().findFirst().orElse(message).trim();
        if (firstLine.startsWith("ERROR:")) {
            firstLine = firstLine.substring("ERROR:".length()).trim();
        }
        return firstLine;
    }
}
