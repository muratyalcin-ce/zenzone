package com.zenzone.controller;

import com.zenzone.service.AuditLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
public class AdminAuditController {

    private static final List<String> TABLES = List.of("app_user", "category", "agenda_event", "reminder", "tag");
    private static final List<String> OPERATIONS = List.of("I", "U", "D");

    private final AuditLogService auditLogService;

    public AdminAuditController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/admin/audit")
    public String audit(@RequestParam(required = false) String table,
                        @RequestParam(required = false) String operation,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        Model model) {
        model.addAttribute("logs", auditLogService.search(table, operation, from, to));
        model.addAttribute("totalCount", auditLogService.count());
        model.addAttribute("tables", TABLES);
        model.addAttribute("operations", OPERATIONS);
        model.addAttribute("selectedTable", table);
        model.addAttribute("selectedOperation", operation);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "admin/audit";
    }
}
