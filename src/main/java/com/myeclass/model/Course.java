package com.myeclass.model;

/** regular가 false면 법정의무교육 같은 비정규 과목이다. */
public record Course(String id, String name, boolean regular) {
    /** 과목에 속하지 않은 개인 할 일이 쓰는 자리. */
    public static final Course PERSONAL = new Course("personal", "내 할 일", true);

    /** 확인한 범위에서 정규 과목의 키는 A, 비정규 과목은 N으로 시작한다. */
    public static Course ofKey(String key, String name) {
        return new Course(key, name, !key.startsWith("N"));
    }
}
