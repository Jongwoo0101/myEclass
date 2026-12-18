package com.myeclass.ai;

import com.myeclass.model.Assignment;

/** AI 공급자를 바꿔 끼우는 지점. 실패도 예외 대신 {@link SummaryOutcome}으로 돌려준다. */
public interface AssignmentSummarizer {
    SummaryOutcome summarize(Assignment assignment) throws InterruptedException;
}
