package com.zenzone.controller;

import com.zenzone.dto.CategoryForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AppUser;
import com.zenzone.model.Category;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CategoryController {

    private final CurrentUserService currentUserService;
    private final CategoryService categoryService;

    public CategoryController(CurrentUserService currentUserService, CategoryService categoryService) {
        this.currentUserService = currentUserService;
        this.categoryService = categoryService;
    }

    @GetMapping("/categories")
    public String list(Model model) {
        AppUser user = currentUserService.require();
        model.addAttribute("categories", categoryService.findByUser(user.id()));
        return "categories/list";
    }

    @GetMapping("/categories/new")
    public String createForm(Model model) {
        model.addAttribute("form", new CategoryForm());
        model.addAttribute("editing", false);
        return "categories/form";
    }

    @PostMapping("/categories")
    public String create(@Valid @ModelAttribute("form") CategoryForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            return "categories/form";
        }
        try {
            categoryService.create(user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Kategori oluşturuldu.");
            return "redirect:/categories";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", false);
            return "categories/form";
        }
    }

    @GetMapping("/categories/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        AppUser user = currentUserService.require();
        Category category = categoryService.requireOwned(id, user.id());
        model.addAttribute("form", categoryService.toForm(category));
        model.addAttribute("editing", true);
        return "categories/form";
    }

    @PostMapping("/categories/{id}")
    public String update(@PathVariable long id,
                         @Valid @ModelAttribute("form") CategoryForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", true);
            return "categories/form";
        }
        try {
            categoryService.update(id, user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Kategori güncellendi.");
            return "redirect:/categories";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", true);
            return "categories/form";
        }
    }

    @PostMapping("/categories/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        try {
            categoryService.delete(id, user.id());
            redirectAttributes.addFlashAttribute("success", "Kategori silindi. Etkinlikler kategorisiz kaldı.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/categories";
    }
}
