package com.myeclass.crawler;

import com.myeclass.config.LmsUrls;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.model.AssignmentDetail.Fact;
import com.myeclass.model.Attachment;
import com.myeclass.model.Course;
import com.myeclass.model.ItemKind;
import com.myeclass.model.LearningItem;
import com.myeclass.model.TodoItem;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

/**
 * 예시 모드의 데이터. 모두 지어낸 내용이며 마감일은 실행한 날을 기준으로 계산한다.
 * 가짜 과제라 열 수 있는 상세 페이지가 없으므로 원문 링크는 모두 eClass 메인이다.
 */
public final class MockLmsDataSource implements LmsDataSource {
    private static final Course OS = new Course("os", "운영체제", true);
    private static final Course DB = new Course("db", "데이터베이스", true);
    private static final Course AI = new Course("ai", "인공지능 개론", true);
    private static final Course MOBILE = new Course("mobile", "모바일 프로그래밍", true);
    private static final Course NETWORK = new Course("network", "컴퓨터 네트워크", true);
    private static final Course SAFETY = new Course("safety", "연구실 안전교육", false);

    private final Clock clock;

    public MockLmsDataSource(Clock clock) {
        this.clock = clock;
    }

    @Override
    public LmsSnapshot fetch(LmsSnapshot previous, Consumer<String> progress) throws InterruptedException {
        progress.accept("예시 데이터를 준비하는 중");
        Thread.sleep(Duration.ofMillis(300));
        List<LearningItem> items = List.of(
                assignment("a1", OS, "스레드 풀 구현 보고서", at(0, 23, 59), false,
                        """
                        고정 크기 스레드 풀을 직접 구현하고, 작업 수와 스레드 수를 바꿔 가며 처리 시간을 측정하세요.

                        1. 작업 큐는 뮤텍스와 조건 변수로 보호합니다. 언어가 제공하는 스레드 풀은 쓸 수 없습니다.
                        2. 스레드 1, 2, 4, 8개에서 각각 5회 측정한 평균을 표와 그래프로 제시합니다.
                        3. 스레드를 늘려도 빨라지지 않는 구간이 있다면 원인을 설명합니다.

                        보고서(PDF)와 소스 코드(ZIP)를 함께 제출하세요. 파일 이름은 학번_이름 형식입니다.""",
                        "허용 (하루 10% 감점)",
                        new Attachment("과제3_안내문.pdf", 248_000), new Attachment("측정_예시.xlsx", 18_400)),
                todo("t0", NETWORK, ItemKind.TEST, "쪽지시험: 전송 계층", at(0, 21, 0)),
                todo("t1", AI, ItemKind.LECTURE, "15주차 강화학습 기초", at(1, 23, 59)),
                todo("t2", DB, ItemKind.TEST, "정규화 퀴즈", at(2, 18, 0)),
                assignment("a2", MOBILE, "최종 프로젝트 발표 자료", at(3, 13, 0), false,
                        "팀별로 10분 발표합니다. 시연 영상을 포함하고, 역할 분담을 마지막 장에 적으세요. 팀장 한 명만 제출합니다.",
                        "불허", new Attachment("평가_기준표.pdf", 96_500)),
                assignment("a3", DB, "도서 대출 시스템 ERD 설계", at(3, 23, 59), false,
                        "요구사항 문서를 읽고 개념 모델과 관계 스키마를 작성하세요. 개체 6개 이상, 다대다 관계 1개 이상이 필요합니다.",
                        "불허", new Attachment("요구사항_명세.docx", 41_200)),
                todo("t5", AI, ItemKind.LECTURE, "15주차 보충 실습", at(3, 23, 59)),
                todo("t3", OS, ItemKind.DISCUSSION, "교착 상태를 피한 경험 나누기", at(6, 23, 59)),
                assignment("a7", NETWORK, "패킷 캡처 분석", at(8, 23, 59), false,
                        "와이어샤크로 HTTPS 접속 과정을 캡처하고 TCP 연결과 TLS 협상 단계를 표시하세요.", "불허"),
                assignment("a4", AI, "손글씨 숫자 분류 모델", at(11, 23, 59), false,
                        "시험용 데이터 정확도 95% 이상이 목표입니다. 학습 과정과 실패한 시도도 함께 적으세요.", "불허"),
                todo("t4", MOBILE, ItemKind.SURVEY, "강의 만족도 조사", at(13, 23, 59)),
                todo("n1", SAFETY, ItemKind.LECTURE, "화학물질 취급 안전", at(13, 23, 59)),
                todo("n2", SAFETY, ItemKind.TEST, "안전교육 확인 시험", at(13, 23, 59)),
                assignment("a6", MOBILE, "화면 전환 실습", at(-2, 23, 59), false,
                        "두 화면 사이에 데이터를 주고받는 앱을 제출하세요.", "허용 (마감 후 7일)"),
                assignment("a5", OS, "프로세스 스케줄링 시뮬레이터", at(-4, 23, 59), true,
                        "FCFS, SJF, 라운드 로빈의 평균 대기 시간을 비교하세요.", "불허"),
                assignment("a8", DB, "SQL 조인 연습", at(-9, 23, 59), true, "연습문제 12개를 풀어 제출하세요.", "불허"));
        return new LmsSnapshot(List.of(OS, DB, AI, MOBILE, NETWORK, SAFETY), items, List.of(), now());
    }

    @Override
    public AssignmentDetail fetchDetail(Assignment assignment) {
        return assignment.detail();
    }

    private Assignment assignment(
            String id, Course course, String title, LocalDateTime due, boolean submitted, String body, String late,
            Attachment... files) {
        List<Fact> facts = List.of(new Fact("제출방식", "온라인"), new Fact("지각제출", late));
        return new Assignment("report:" + id, course, title, due, submitted,
                new AssignmentDetail(body, facts, List.of(files), now()), LmsUrls.MAIN);
    }

    private static TodoItem todo(String id, Course course, ItemKind kind, String title, LocalDateTime due) {
        return new TodoItem(id, course, kind, title, due, LmsUrls.MAIN);
    }

    private LocalDateTime at(int days, int hour, int minute) {
        return now().toLocalDate().plusDays(days).atTime(hour, minute);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
