package com.zenzone.controller;

import com.zenzone.dto.EventFilter;
import com.zenzone.dto.EventForm;
import com.zenzone.dto.ReminderForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AgendaEvent;
import com.zenzone.model.AppUser;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.CategoryService;
import com.zenzone.service.EventService;
import com.zenzone.service.ReminderService;
import com.zenzone.service.TagService;
import com.zenzone.util.TimeUtils;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class EventController {

    private final CurrentUserService currentUserService;
    private final EventService eventService;
    private final CategoryService categoryService;
    private final ReminderService reminderService;
    private final TagService tagService;

    public EventController(CurrentUserService currentUserService, EventService eventService,
                           CategoryService categoryService, ReminderService reminderService,
                           TagService tagService) {
        this.currentUserService = currentUserService;
        this.eventService = eventService;
        this.categoryService = categoryService;
        this.reminderService = reminderService;
        this.tagService = tagService;
    }

    @GetMapping("/events")
    public String list(@ModelAttribute("filter") EventFilter filter, Model model) {
        AppUser user = currentUserService.require();
        applyDefaultRange(filter);
        model.addAttribute("events", eventService.search(user.id(), filter));
        addOptions(model, user);
        return "events/list";
    }

    @GetMapping("/events/new")
    public String createForm(Model model) {
        AppUser user = currentUserService.require();
        EventForm form = new EventForm();
        LocalDateTime start = TimeUtils.toLocal(TimeUtils.now().plusHours(1).withMinute(0).withSecond(0).withNano(0));
        form.setStartsAt(start);
        form.setEndsAt(start.plusHours(1));
        model.addAttribute("form", form);
        model.addAttribute("editing", false);
        addOptions(model, user);
        return "events/form";
    }

    @PostMapping("/events")
    public String create(@Valid @ModelAttribute("form") EventForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            addOptions(model, user);
            return "events/form";
        }
        try {
            long eventId = eventService.create(user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Etkinlik oluşturuldu.");
            return "redirect:/events/" + eventId;
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", false);
            addOptions(model, user);
            return "events/form";
        }
    }

    @GetMapping("/events/{id}")
    public String detail(@PathVariable long id, Model model) {
        AppUser user = currentUserService.require();
        AgendaEvent event = eventService.requireOwned(id, user.id());

        ReminderForm reminderForm = new ReminderForm();
        reminderForm.setEventId(id);
        reminderForm.setRemindAt(TimeUtils.toLocal(event.startsAt().minusMinutes(30)));

        model.addAttribute("event", event);
        model.addAttribute("reminders", reminderService.findByEvent(id, user.id()));
        model.addAttribute("reminderForm", reminderForm);
        return "events/detail";
    }

    @GetMapping("/events/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        AppUser user = currentUserService.require();
        AgendaEvent event = eventService.requireOwned(id, user.id());
        model.addAttribute("form", eventService.toForm(event));
        model.addAttribute("editing", true);
        addOptions(model, user);
        return "events/form";
    }

    @PostMapping("/events/{id}")
    public String update(@PathVariable long id,
                         @Valid @ModelAttribute("form") EventForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", true);
            addOptions(model, user);
            return "events/form";
        }
        try {
            eventService.update(id, user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Etkinlik güncellendi.");
            return "redirect:/events/" + id;
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", true);
            addOptions(model, user);
            return "events/form";
        }
    }

    @PostMapping("/events/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        try {
            eventService.delete(id, user.id());
            redirectAttributes.addFlashAttribute("success", "Etkinlik silindi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/status")
    public String status(@PathVariable long id, @RequestParam String status,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        try {
            eventService.setStatus(id, user.id(), status);
            redirectAttributes.addFlashAttribute("success", "Etkinlik durumu güncellendi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/events/" + id;
    }

    private void addOptions(Model model, AppUser user) {
        model.addAttribute("categories", categoryService.findByUser(user.id()));
        model.addAttribute("tags", tagService.findByUser(user.id()));
        model.addAttribute("statuses", List.of("PLANNED", "DONE", "CANCELLED"));
    }

    private void applyDefaultRange(EventFilter filter) {
        if (filter.getFrom() == null) {
            filter.setFrom(TimeUtils.today().minusDays(30));
        }
        if (filter.getTo() == null) {
            filter.setTo(TimeUtils.today().plusDays(60));
        }
        if (filter.getFrom().isAfter(filter.getTo())) {
            LocalDate temporary = filter.getFrom();
            filter.setFrom(filter.getTo());
            filter.setTo(temporary);
        }
    }
}
