package com.zenzone.controller;

import com.zenzone.dto.PasswordForm;
import com.zenzone.dto.ProfileForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AppUser;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final CurrentUserService currentUserService;
    private final UserService userService;

    public ProfileController(CurrentUserService currentUserService, UserService userService) {
        this.currentUserService = currentUserService;
        this.userService = userService;
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        AppUser user = currentUserService.require();
        model.addAttribute("profileForm", profileForm(user));
        model.addAttribute("passwordForm", new PasswordForm());
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm profileForm,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("passwordForm", new PasswordForm());
            return "profile";
        }
        try {
            userService.updateProfile(user.id(), profileForm);
            redirectAttributes.addFlashAttribute("success", "Profil güncellendi.");
            return "redirect:/profile";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("passwordForm", new PasswordForm());
            return "profile";
        }
    }

    @PostMapping("/profile/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordForm passwordForm,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("profileForm", profileForm(user));
            return "profile";
        }
        try {
            userService.changePassword(user.id(), passwordForm);
            redirectAttributes.addFlashAttribute("success", "Şifre güncellendi.");
            return "redirect:/profile";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("profileForm", profileForm(user));
            return "profile";
        }
    }

    private ProfileForm profileForm(AppUser user) {
        ProfileForm form = new ProfileForm();
        form.setFullName(user.fullName());
        form.setEmail(user.email());
        return form;
    }
}
