package com.zenzone.controller;

import com.zenzone.model.AppUser;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.EventService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final CurrentUserService currentUserService;
    private final EventService eventService;

    public DashboardController(CurrentUserService currentUserService, EventService eventService) {
        this.currentUserService = currentUserService;
        this.eventService = eventService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        AppUser user = currentUserService.require();
        model.addAttribute("stats", eventService.stats(user.id()));
        model.addAttribute("todayEvents", eventService.findToday(user.id()));
        model.addAttribute("upcomingEvents", eventService.findUpcoming(user.id(), 7));
        return "dashboard";
    }
}
