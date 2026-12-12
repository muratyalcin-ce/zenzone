package com.zenzone.controller;

import com.zenzone.dto.UserForm;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AdminUserController {

    private static final List<String> ROLES = List.of("ADMIN", "USER");

    private final CurrentUserService currentUserService;
    private final UserService userService;

    public AdminUserController(CurrentUserService currentUserService, UserService userService) {
        this.currentUserService = currentUserService;
        this.userService = userService;
    }

    @GetMapping("/admin/users")
    public String list(Model model) {
        var users = userService.findAll();
        model.addAttribute("users", users);
        model.addAttribute("activeCount", users.stream().filter(AppUser::active).count());
        model.addAttribute("adminCount", users.stream().filter(AppUser::isAdmin).count());
        return "admin/users";
    }

    @GetMapping("/admin/users/new")
    public String createForm(Model model) {
        UserForm form = new UserForm();
        form.setActive(true);
        form.setRole("USER");
        model.addAttribute("form", form);
        model.addAttribute("editing", false);
        model.addAttribute("roles", ROLES);
        return "admin/user-form";
    }

    @PostMapping("/admin/users")
    public String create(@Valid @ModelAttribute("form") UserForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            model.addAttribute("roles", ROLES);
            return "admin/user-form";
        }
        try {
            userService.create(form);
            redirectAttributes.addFlashAttribute("success", "Kullanıcı oluşturuldu.");
            return "redirect:/admin/users";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", false);
            model.addAttribute("roles", ROLES);
            return "admin/user-form";
        }
    }

    @GetMapping("/admin/users/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        AppUser user = userService.requireById(id);
        UserForm form = new UserForm();
        form.setId(user.id());
        form.setUsername(user.username());
        form.setEmail(user.email());
        form.setFullName(user.fullName());
        form.setRole(user.roleName());
        form.setActive(user.active());
        model.addAttribute("form", form);
        model.addAttribute("editing", true);
        model.addAttribute("roles", ROLES);
        return "admin/user-form";
    }

    @PostMapping("/admin/users/{id}")
    public String update(@PathVariable long id,
                         @Valid @ModelAttribute("form") UserForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser current = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", true);
            model.addAttribute("roles", ROLES);
            return "admin/user-form";
        }
        try {
            userService.update(id, form, current.id());
            redirectAttributes.addFlashAttribute("success", "Kullanıcı güncellendi.");
            return "redirect:/admin/users";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", true);
            model.addAttribute("roles", ROLES);
            return "admin/user-form";
        }
    }

    @PostMapping("/admin/users/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes) {
        AppUser current = currentUserService.require();
        try {
            userService.delete(id, current.id());
            redirectAttributes.addFlashAttribute("success", "Kullanıcı silindi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/{id}/toggle")
    public String toggle(@PathVariable long id, RedirectAttributes redirectAttributes) {
        AppUser current = currentUserService.require();
        try {
            userService.toggleActive(id, current.id());
            redirectAttributes.addFlashAttribute("success", "Kullanıcı durumu güncellendi.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/users";
    }
}
