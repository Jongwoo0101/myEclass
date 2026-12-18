package com.myeclass.model;

import java.net.URI;
import java.time.LocalDateTime;

/** detail은 상세 페이지를 아직 읽지 않았으면 null이다. */
public record Assignment(
        String id,
        Course course,
        String title,
        LocalDateTime dueAt,
        boolean submitted,
        AssignmentDetail detail,
        URI sourceUrl)
        implements LearningItem {

    public Assignment withDetail(AssignmentDetail newDetail) {
        return new Assignment(id, course, title, dueAt, submitted, newDetail, sourceUrl);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.ASSIGNMENT;
    }

    @Override
    public boolean completed() {
        return submitted;
    }

    @Override
    public String body() {
        return detail == null ? "" : detail.body();
    }
}
