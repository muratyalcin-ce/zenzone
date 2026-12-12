package com.zenzone.service;

import com.zenzone.dto.ReminderForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.Reminder;
import com.zenzone.repository.ReminderRepository;
import com.zenzone.util.TimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final EventService eventService;

    public ReminderService(ReminderRepository reminderRepository, EventService eventService) {
        this.reminderRepository = reminderRepository;
        this.eventService = eventService;
    }

    public List<Reminder> findByEvent(long eventId, long userId) {
        eventService.requireOwned(eventId, userId);
        return reminderRepository.findByEventId(eventId);
    }

    @Transactional
    public void create(long eventId, long userId, ReminderForm form) {
        eventService.requireOwned(eventId, userId);
        if (form.getRemindAt() == null) {
            throw new BusinessException("Hatırlatma zamanı zorunludur.");
        }
        reminderRepository.createReminder(
                eventId,
                userId,
                TimeUtils.toOffset(form.getRemindAt()),
                trimToNull(form.getMessage())
        );
    }

    @Transactional
    public void update(long reminderId, long userId, ReminderForm form) {
        if (form.getRemindAt() == null) {
            throw new BusinessException("Hatırlatma zamanı zorunludur.");
        }
        reminderRepository.updateReminder(
                reminderId,
                userId,
                TimeUtils.toOffset(form.getRemindAt()),
                trimToNull(form.getMessage())
        );
    }

    @Transactional
    public void delete(long reminderId, long userId) {
        reminderRepository.deleteReminder(reminderId, userId);
    }

    public ReminderForm toForm(Reminder reminder) {
        ReminderForm form = new ReminderForm();
        form.setId(reminder.id());
        form.setEventId(reminder.eventId());
        form.setRemindAt(TimeUtils.toLocal(reminder.remindAt()));
        form.setMessage(reminder.message());
        return form;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
