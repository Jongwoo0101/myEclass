package com.myeclass.ai;

import com.myeclass.model.Assignment;
import com.myeclass.model.SummaryResult;
import java.time.Duration;
import java.util.List;

/** 예시 모드용. 첫 과제에만 맞는 요약을 준비해 두었다. */
public final class MockSummarizer implements AssignmentSummarizer {
    private static final SummaryResult SAMPLE = new SummaryResult(
            List.of(
                    "고정 크기 스레드 풀을 직접 구현합니다.",
                    "스레드 1, 2, 4, 8개에서 5회씩 측정해 평균을 냅니다.",
                    "성능이 늘지 않는 구간의 원인을 설명합니다."),
            "오늘 23:59까지 보고서 PDF와 소스 코드 ZIP을 온라인으로 제출",
            List.of("언어가 제공하는 스레드 풀은 쓸 수 없습니다.", "늦으면 하루에 10%씩 감점됩니다.", "파일 이름은 학번_이름 형식입니다."),
            List.of(
                    "작업 큐와 조건 변수 구현하기",
                    "스레드 수를 바꿔 5회씩 측정하기",
                    "표와 그래프 만들기",
                    "원인 분석을 적고 PDF로 저장하기",
                    "파일 이름을 확인하고 제출하기"));

    @Override
    public SummaryOutcome summarize(Assignment assignment) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(900));
        return assignment.id().equals("report:a1")
                ? new SummaryOutcome.Ready(SAMPLE)
                : new SummaryOutcome.Failed("예시 모드에서는 '스레드 풀 구현 보고서'만 요약할 수 있습니다.");
    }
}
