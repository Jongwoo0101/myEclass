package com.myeclass.model;

import java.time.LocalDateTime;
import java.util.List;

/** 과제 상세 페이지에서 읽은 내용. facts는 제출방식·지각제출처럼 표에 있던 짧은 정보다. */
public record AssignmentDetail(
        String body, List<Fact> facts, List<Attachment> attachments, LocalDateTime fetchedAt) {

    public record Fact(String name, String value) {}

    public AssignmentDetail {
        facts = List.copyOf(facts);
        attachments = List.copyOf(attachments);
    }
}
