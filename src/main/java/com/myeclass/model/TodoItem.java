package com.myeclass.model;

import java.net.URI;
import java.time.LocalDateTime;

/** eClass 할 일 목록에서 온 과제 외의 항목. 목록에는 끝내지 않은 것만 나오므로 항상 미완료다. */
public record TodoItem(
        String id, Course course, ItemKind kind, String title, LocalDateTime dueAt, URI sourceUrl)
        implements LearningItem {

    public TodoItem {
        if (kind == ItemKind.ASSIGNMENT || kind == ItemKind.PERSONAL) {
            throw new IllegalArgumentException("TodoItem으로 만들 수 없는 종류: " + kind);
        }
    }

    @Override
    public boolean completed() {
        return false;
    }

    @Override
    public String body() {
        return "";
    }
}
