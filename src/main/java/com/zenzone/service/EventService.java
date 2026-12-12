package com.zenzone.service;

import com.zenzone.dto.EventFilter;
import com.zenzone.dto.EventForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.exception.NotFoundException;
import com.zenzone.model.AgendaEvent;
import com.zenzone.model.DashboardStats;
import com.zenzone.repository.EventRepository;
import com.zenzone.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final CategoryService categoryService;
    private final TagService tagService;

    public EventService(EventRepository eventRepository, CategoryService categoryService,
                        TagService tagService) {
        this.eventRepository = eventRepository;
        this.categoryService = categoryService;
        this.tagService = tagService;
    }

    public List<AgendaEvent> search(long userId, EventFilter filter) {
        OffsetDateTime from = filter.getFrom() == null ? null : TimeUtils.startOfDay(filter.getFrom());
        OffsetDateTime to = filter.getTo() == null ? null : TimeUtils.endOfDayExclusive(filter.getTo());
        return eventRepository.search(userId, filter, from, to);
    }

    public AgendaEvent requireOwned(long eventId, long userId) {
        return eventRepository.findByIdAndUserId(eventId, userId)
                .orElseThrow(() -> new NotFoundException("Etkinlik bulunamadı."));
    }

    @Transactional
    public long create(long userId, EventForm form) {
        if (form.getCategoryId() != null) {
            categoryService.requireOwned(form.getCategoryId(), userId);
        }
        long eventId = eventRepository.createEvent(
                userId,
                form.getCategoryId(),
                form.getTitle().trim(),
                trimToNull(form.getDescription()),
                trimToNull(form.getLocation()),
                TimeUtils.toOffset(form.getStartsAt()),
                TimeUtils.toOffset(form.getEndsAt()),
                form.getPriority()
        );
        eventRepository.setEventTags(eventId, userId, form.getTagIds());
        return eventId;
    }

    @Transactional
    public void update(long eventId, long userId, EventForm form) {
        requireOwned(eventId, userId);
        if (form.getCategoryId() != null) {
            categoryService.requireOwned(form.getCategoryId(), userId);
        }
        eventRepository.updateEvent(
                eventId,
                userId,
                form.getCategoryId(),
                form.getTitle().trim(),
                trimToNull(form.getDescription()),
                trimToNull(form.getLocation()),
                TimeUtils.toOffset(form.getStartsAt()),
                TimeUtils.toOffset(form.getEndsAt()),
                form.getStatus() == null ? "PLANNED" : form.getStatus(),
                form.getPriority()
        );
        eventRepository.setEventTags(eventId, userId, form.getTagIds());
    }

    @Transactional
    public void delete(long eventId, long userId) {
        eventRepository.deleteEvent(eventId, userId);
    }

    @Transactional
    public void setStatus(long eventId, long userId, String status) {
        if (!List.of("PLANNED", "DONE", "CANCELLED").contains(status)) {
            throw new BusinessException("Geçersiz etkinlik durumu.");
        }
        eventRepository.setStatus(eventId, userId, status);
    }

    public List<AgendaEvent> findToday(long userId) {
        return eventRepository.findToday(userId);
    }

    public List<AgendaEvent> findUpcoming(long userId, int days) {
        return eventRepository.findUpcoming(userId, days);
    }

    public DashboardStats stats(long userId) {
        return eventRepository.stats(userId);
    }

    public EventForm toForm(AgendaEvent event) {
        EventForm form = new EventForm();
        form.setId(event.id());
        form.setCategoryId(event.categoryId());
        form.setTitle(event.title());
        form.setDescription(event.description());
        form.setLocation(event.location());
        form.setStartsAt(TimeUtils.toLocal(event.startsAt()));
        form.setEndsAt(TimeUtils.toLocal(event.endsAt()));
        form.setStatus(event.status());
        form.setPriority(event.priority());
        form.setTagIds(tagService.findTagIdsForEvent(event.id()));
        return form;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
