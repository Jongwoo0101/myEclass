package com.myeclass.model;

import java.util.List;

/** 과제 AI 요약. 화면은 이 구조만 알고, 어떤 AI가 만들었는지는 모른다. */
public record SummaryResult(
        List<String> requirements,
        String submission,
        List<String> cautions,
        List<String> checklist) {

    public SummaryResult {
        requirements = List.copyOf(requirements);
        cautions = List.copyOf(cautions);
        checklist = List.copyOf(checklist);
    }
}
