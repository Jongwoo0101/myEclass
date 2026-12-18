package com.myeclass.model;

/** 목록을 나누는 구간. 선언 순서가 화면 순서다. */
public enum DueGroup {
    OVERDUE("마감 지남"),
    TODAY("오늘"),
    WEEK("7일 안"),
    LATER("그 이후"),
    NONE("마감 없음"),
    /** 비정규 과목은 마감과 상관없이 따로 묶는다. */
    IRREGULAR("비정규 과목"),
    DONE("완료");

    private final String label;

    DueGroup(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
