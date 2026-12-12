package com.zenzone.service;

import com.zenzone.model.AuditLog;
import com.zenzone.repository.AuditLogRepository;
import com.zenzone.util.TimeUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AuditLogService {

    private static final int LIMIT = 250;

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public List<AuditLog> search(String tableName, String operation, LocalDate from, LocalDate to) {
        return auditLogRepository.search(
                tableName,
                operation,
                from == null ? null : TimeUtils.startOfDay(from),
                to == null ? null : TimeUtils.endOfDayExclusive(to),
                LIMIT
        );
    }

    public long count() {
        return auditLogRepository.count();
    }
}
