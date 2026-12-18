package com.myeclass.model;

/** eClass 할 일 목록의 분류와 일대일로 대응한다(docs/lms-structure.md 참고). */
public enum ItemKind {
    ASSIGNMENT("과제"),
    LECTURE("온라인강의"),
    PROJECT("팀프로젝트"),
    DISCUSSION("토론"),
    TEST("시험"),
    SURVEY("설문"),
    POLL("투표"),
    /** 앱에서 직접 등록한 할 일. eClass에는 없다. */
    PERSONAL("내 할 일");

    private final String label;

    ItemKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
