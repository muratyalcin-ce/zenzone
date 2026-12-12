package com.zenzone.controller;

import com.zenzone.model.AppUser;
import com.zenzone.security.CurrentUserService;
import com.zenzone.util.TimeUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.OffsetDateTime;

@ControllerAdvice
public class GlobalModelAdvice {

    private final CurrentUserService currentUserService;

    public GlobalModelAdvice(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @ModelAttribute("currentUser")
    public AppUser currentUser() {
        return currentUserService.getOrNull();
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin() {
        return currentUserService.isAdmin();
    }

    @ModelAttribute("now")
    public OffsetDateTime now() {
        return TimeUtils.now();
    }

    @ModelAttribute("activeNav")
    public String activeNav(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/events")) {
            return "events";
        }
        if (uri.startsWith("/categories")) {
            return "categories";
        }
        if (uri.startsWith("/tags")) {
            return "tags";
        }
        if (uri.startsWith("/reports")) {
            return "reports";
        }
        if (uri.startsWith("/admin/users")) {
            return "admin-users";
        }
        if (uri.startsWith("/admin/audit")) {
            return "admin-audit";
        }
        if (uri.startsWith("/admin/reports")) {
            return "admin-reports";
        }
        if (uri.startsWith("/profile")) {
            return "profile";
        }
        return "dashboard";
    }
}
