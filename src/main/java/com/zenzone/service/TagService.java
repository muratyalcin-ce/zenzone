package com.zenzone.service;

import com.zenzone.dto.TagForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.exception.NotFoundException;
import com.zenzone.model.Tag;
import com.zenzone.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    public List<Tag> findByUser(long userId) {
        return tagRepository.findByUserId(userId);
    }

    public Tag requireOwned(long id, long userId) {
        return tagRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Etiket bulunamadı."));
    }

    @Transactional
    public void create(long userId, TagForm form) {
        String name = form.getName().trim();
        if (tagRepository.nameExists(userId, name, null)) {
            throw new BusinessException("Bu isimde bir etiket zaten var.");
        }
        tagRepository.insert(userId, name, normalizeColor(form.getColor()));
    }

    @Transactional
    public void update(long id, long userId, TagForm form) {
        requireOwned(id, userId);
        String name = form.getName().trim();
        if (tagRepository.nameExists(userId, name, id)) {
            throw new BusinessException("Bu isimde bir etiket zaten var.");
        }
        tagRepository.update(id, userId, name, normalizeColor(form.getColor()));
    }

    @Transactional
    public void delete(long id, long userId) {
        requireOwned(id, userId);
        tagRepository.delete(id, userId);
    }

    public List<Long> findTagIdsForEvent(long eventId) {
        return tagRepository.findTagIdsByEventId(eventId);
    }

    public TagForm toForm(Tag tag) {
        TagForm form = new TagForm();
        form.setId(tag.id());
        form.setName(tag.name());
        form.setColor(tag.color());
        return form;
    }

    private String normalizeColor(String color) {
        return color == null || color.isBlank() ? "#64748b" : color.trim();
    }
}
