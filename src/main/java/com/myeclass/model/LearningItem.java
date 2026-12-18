package com.myeclass.model;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Optional;

/** 목록과 캘린더에 함께 나오는 항목. eClass 항목과 직접 등록한 할 일을 같은 방식으로 다룬다. */
public sealed interface LearningItem permits Assignment, TodoItem, PersonalTask {
    String id();

    Course course();

    ItemKind kind();

    String title();

    /** 마감이 없으면 null. 밖에서는 {@link #due()}를 쓴다. */
    LocalDateTime dueAt();

    boolean completed();

    /** 검색에 쓰는 본문. 아직 불러오지 않았으면 빈 문자열이다. */
    String body();

    /** eClass 원문 주소. 직접 등록한 할 일은 null. */
    URI sourceUrl();

    /** 날짜만 정한 할 일이면 true. 시각을 화면에 쓰지 않는다. */
    default boolean allDay() {
        return false;
    }

    default Optional<LocalDateTime> due() {
        return Optional.ofNullable(dueAt());
    }
}
