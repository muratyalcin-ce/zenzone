package com.zenzone.controller;

import com.zenzone.dto.ReminderForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AppUser;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReminderController {

    private final CurrentUserService currentUserService;
    private final ReminderService reminderService;

    public ReminderController(CurrentUserService currentUserService, ReminderService reminderService) {
        this.currentUserService = currentUserService;
        this.reminderService = reminderService;
    }

    @PostMapping("/events/{eventId}/reminders")
    public String create(@PathVariable long eventId,
                         @Valid @ModelAttribute("reminderForm") ReminderForm form,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        form.setEventId(eventId);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", firstError(bindingResult));
            return "redirect:/events/" + eventId;
        }
        try {
            reminderService.create(eventId, user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Hatırlatma eklendi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/events/" + eventId;
    }

    @PostMapping("/events/{eventId}/reminders/{reminderId}")
    public String update(@PathVariable long eventId,
                         @PathVariable long reminderId,
                         @Valid @ModelAttribute("reminderForm") ReminderForm form,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        form.setEventId(eventId);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", firstError(bindingResult));
            return "redirect:/events/" + eventId;
        }
        try {
            reminderService.update(reminderId, user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Hatırlatma güncellendi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/events/" + eventId;
    }

    @PostMapping("/events/{eventId}/reminders/{reminderId}/delete")
    public String delete(@PathVariable long eventId,
                         @PathVariable long reminderId,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        try {
            reminderService.delete(reminderId, user.id());
            redirectAttributes.addFlashAttribute("success", "Hatırlatma silindi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/events/" + eventId;
    }

    private String firstError(BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError != null) {
            return fieldError.getDefaultMessage();
        }
        return "Lütfen form alanlarını kontrol edin.";
    }
}
