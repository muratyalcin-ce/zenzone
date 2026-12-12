package com.zenzone.controller;

import com.zenzone.dto.TagForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AppUser;
import com.zenzone.model.Tag;
import com.zenzone.security.CurrentUserService;
import com.zenzone.service.TagService;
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
public class TagController {

    private final CurrentUserService currentUserService;
    private final TagService tagService;

    public TagController(CurrentUserService currentUserService, TagService tagService) {
        this.currentUserService = currentUserService;
        this.tagService = tagService;
    }

    @GetMapping("/tags")
    public String list(Model model) {
        AppUser user = currentUserService.require();
        model.addAttribute("tags", tagService.findByUser(user.id()));
        return "tags/list";
    }

    @GetMapping("/tags/new")
    public String createForm(Model model) {
        model.addAttribute("form", new TagForm());
        model.addAttribute("editing", false);
        return "tags/form";
    }

    @PostMapping("/tags")
    public String create(@Valid @ModelAttribute("form") TagForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            return "tags/form";
        }
        try {
            tagService.create(user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Etiket oluşturuldu.");
            return "redirect:/tags";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", false);
            return "tags/form";
        }
    }

    @GetMapping("/tags/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        AppUser user = currentUserService.require();
        Tag tag = tagService.requireOwned(id, user.id());
        model.addAttribute("form", tagService.toForm(tag));
        model.addAttribute("editing", true);
        return "tags/form";
    }

    @PostMapping("/tags/{id}")
    public String update(@PathVariable long id,
                         @Valid @ModelAttribute("form") TagForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", true);
            return "tags/form";
        }
        try {
            tagService.update(id, user.id(), form);
            redirectAttributes.addFlashAttribute("success", "Etiket güncellendi.");
            return "redirect:/tags";
        } catch (BusinessException exception) {
            bindingResult.reject("business", exception.getMessage());
            model.addAttribute("editing", true);
            return "tags/form";
        }
    }

    @PostMapping("/tags/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes) {
        AppUser user = currentUserService.require();
        try {
            tagService.delete(id, user.id());
            redirectAttributes.addFlashAttribute("success", "Etiket silindi. Etkinliklerden bağlantıları kaldırıldı.");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/tags";
    }
}
