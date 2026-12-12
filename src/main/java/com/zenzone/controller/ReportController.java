package com.zenzone.controller;

import com.zenzone.dto.ReportFilter;
import com.zenzone.model.AppUser;
import com.zenzone.model.CategorySummary;
import com.zenzone.model.DailyCount;
import com.zenzone.model.UserSummary;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@Controller
public class ReportController {

    private final CurrentUserService currentUserService;
    private final ReportService reportService;

    public ReportController(CurrentUserService currentUserService, ReportService reportService) {
        this.currentUserService = currentUserService;
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    public String userReports(@ModelAttribute("filter") ReportFilter filter, Model model) {
        AppUser user = currentUserService.require();
        ReportService.DateRange range = reportService.normalize(filter);
        filter.setFrom(range.fromDate());
        filter.setTo(range.toDate());

        List<CategorySummary> categories = reportService.categorySummary(user.id(), filter);
        List<DailyCount> daily = reportService.dailyCounts(user.id(), filter);

        long totalEvents = categories.stream().mapToLong(CategorySummary::eventCount).sum();
        long doneEvents = categories.stream().mapToLong(CategorySummary::doneCount).sum();
        long totalMinutes = categories.stream().mapToLong(CategorySummary::totalMinutes).sum();
        long completion = totalEvents == 0 ? 0 : Math.round(doneEvents * 100.0 / totalEvents);
        long maxDaily = Math.max(1, daily.stream().mapToLong(DailyCount::eventCount).max().orElse(1));

        model.addAttribute("categories", categories);
        model.addAttribute("daily", daily);
        model.addAttribute("totalEvents", totalEvents);
        model.addAttribute("doneEvents", doneEvents);
        model.addAttribute("totalMinutes", totalMinutes);
        model.addAttribute("completion", completion);
        model.addAttribute("maxDaily", maxDaily);
        model.addAttribute("range", range);
        return "reports/index";
    }

    @GetMapping("/admin/reports")
    public String adminReports(Model model) {
        List<UserSummary> users = reportService.adminUserSummary();
        long totalEvents = users.stream().mapToLong(UserSummary::eventCount).sum();
        long totalCategories = users.stream().mapToLong(UserSummary::categoryCount).sum();
        long activeUsers = users.stream().filter(UserSummary::active).count();

        model.addAttribute("users", users);
        model.addAttribute("totalEvents", totalEvents);
        model.addAttribute("totalCategories", totalCategories);
        model.addAttribute("activeUsers", activeUsers);
        return "admin/reports";
    }
}
