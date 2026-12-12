package com.zenzone.service;

import com.zenzone.dto.CategoryForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.exception.NotFoundException;
import com.zenzone.model.Category;
import com.zenzone.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> findByUser(long userId) {
        return categoryRepository.findByUserId(userId);
    }

    public Category requireOwned(long id, long userId) {
        return categoryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Kategori bulunamadı."));
    }

    @Transactional
    public void create(long userId, CategoryForm form) {
        String name = form.getName().trim();
        if (categoryRepository.nameExists(userId, name, null)) {
            throw new BusinessException("Bu isimde bir kategori zaten var.");
        }
        categoryRepository.insert(userId, name, normalizeColor(form.getColor()), trimToNull(form.getDescription()));
    }

    @Transactional
    public void update(long id, long userId, CategoryForm form) {
        requireOwned(id, userId);
        String name = form.getName().trim();
        if (categoryRepository.nameExists(userId, name, id)) {
            throw new BusinessException("Bu isimde bir kategori zaten var.");
        }
        categoryRepository.update(id, userId, name, normalizeColor(form.getColor()), trimToNull(form.getDescription()));
    }

    @Transactional
    public void delete(long id, long userId) {
        requireOwned(id, userId);
        categoryRepository.delete(id, userId);
    }

    public CategoryForm toForm(Category category) {
        CategoryForm form = new CategoryForm();
        form.setId(category.id());
        form.setName(category.name());
        form.setColor(category.color());
        form.setDescription(category.description());
        return form;
    }

    private String normalizeColor(String color) {
        return color == null || color.isBlank() ? "#4f46e5" : color.trim();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
