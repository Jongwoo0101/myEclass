package com.myeclass.model;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/** 앱에서 직접 등록한 할 일. time이 null이면 그날 안에만 하면 되는 일이다. */
public record PersonalTask(
        String id, Course course, String title, LocalDate date, LocalTime time, String note, boolean completed)
        implements LearningItem {

    public static PersonalTask create(String title, LocalDate date, LocalTime time, Course course) {
        return new PersonalTask("my:" + UUID.randomUUID(), course == null ? Course.PERSONAL : course, title, date,
                time, "", false);
    }

    public PersonalTask withCompleted(boolean value) {
        return new PersonalTask(id, course, title, date, time, note, value);
    }

    public PersonalTask withDate(LocalDate newDate) {
        return new PersonalTask(id, course, title, newDate, newDate == null ? null : time, note, completed);
    }

    public PersonalTask withSchedule(LocalDate newDate, LocalTime newTime) {
        return new PersonalTask(id, course, title, newDate, newDate == null ? null : newTime, note, completed);
    }

    public PersonalTask withText(String newTitle, String newNote) {
        return new PersonalTask(id, course, newTitle, date, time, newNote, completed);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.PERSONAL;
    }

    @Override
    public LocalDateTime dueAt() {
        return date == null ? null : date.atTime(time == null ? LocalTime.of(23, 59) : time);
    }

    @Override
    public boolean allDay() {
        return date != null && time == null;
    }

    @Override
    public String body() {
        return note;
    }

    @Override
    public URI sourceUrl() {
        return null;
    }
}
