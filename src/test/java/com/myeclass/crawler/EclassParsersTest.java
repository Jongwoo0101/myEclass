package com.myeclass.crawler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.myeclass.Fixtures;
import com.myeclass.crawler.EclassParsers.Detail;
import com.myeclass.crawler.EclassParsers.ReportPage;
import com.myeclass.crawler.EclassParsers.TodoRow;
import com.myeclass.model.AssignmentDetail.Fact;
import com.myeclass.model.Attachment;
import com.myeclass.model.Course;
import com.myeclass.model.ItemKind;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class EclassParsersTest {
    private static final Course OS = Course.ofKey("A20260TEST00101", "운영체제");

    @Test
    void 과목_이름은_잘리지_않고_정규와_비정규를_구분한다() {
        List<Course> courses = EclassParsers.courses(Fixtures.html("main"));
        assertEquals(List.of("운영체제", "데이터베이스", "[안전센터] 연구실 안전교육 (학부생)"),
                courses.stream().map(Course::name).toList());
        assertEquals(List.of(true, true, false), courses.stream().map(Course::regular).toList());
    }

    @Test
    void 로그아웃_링크가_있어야_로그인한_것으로_본다() {
        assertTrue(EclassParsers.isSignedIn(Fixtures.html("main")));
        assertFalse(EclassParsers.isSignedIn(Fixtures.html("sso_login")));
    }

    @Test
    void 할_일의_분류_제목_마감을_읽고_모르는_분류는_건너뛴다() {
        List<TodoRow> rows = EclassParsers.todos(Fixtures.html("todo_list"));
        assertEquals(3, rows.size());
        assertEquals(new TodoRow("A20260TEST00101", "9000001", "report", ItemKind.ASSIGNMENT,
                "스레드 보고서(~12/18 18:00)", LocalDateTime.of(2026, 12, 18, 18, 0)), rows.get(0));
        assertEquals(ItemKind.LECTURE, rows.get(1).kind());
    }

    @Test
    void 기간으로_적힌_시험은_끝나는_시각이_마감이다() {
        assertEquals(LocalDateTime.of(2026, 12, 31, 23, 59),
                EclassParsers.todos(Fixtures.html("todo_list")).get(2).dueAt());
    }

    @Test
    void 과제_목록에서_제출_여부를_구분한다() {
        ReportPage page = EclassParsers.reports(Fixtures.html("report_list"), OS);
        assertEquals(List.of(false, true), page.assignments().stream().map(a -> a.submitted()).toList());
        assertEquals(List.of("report:9000001", "report:9000000"),
                page.assignments().stream().map(a -> a.id()).toList());
        assertEquals(1, page.lastNumber());
    }

    @Test
    void 빈_과제_목록은_빈_결과다() {
        assertTrue(EclassParsers.reports(Fixtures.html("report_list_empty"), OS).assignments().isEmpty());
    }

    @Test
    void 상세에서_본문과_과제_첨부만_읽는다() {
        Detail detail = EclassParsers.detail(Fixtures.html("report_view")).orElseThrow();
        assertEquals("스레드 풀을 구현하세요.\n\n· 보고서 PDF\n\n· 소스 코드 ZIP\n\n문의는\n게시판으로", detail.body());
        assertEquals("ASSIGNFILE001", detail.contentId().orElseThrow());
        assertEquals(List.of("제출방식", "게시일", "배점", "지각제출"),
                detail.facts().stream().map(Fact::name).toList());
    }

    @Test
    void 첨부파일의_이름과_크기를_나눈다() {
        assertEquals(List.of(new Attachment("11장_연습(최종).pdf", 403_968), new Attachment("실습 자료.zip", 13_107_200)),
                EclassParsers.attachments(Fixtures.html("file_list")));
    }

    @Test
    void 오전_12시는_0시_오후_12시는_정오다() {
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), EclassParsers.lastDate("2026.12.02 오전 12:00"));
        assertEquals(LocalDateTime.of(2026, 12, 2, 12, 5), EclassParsers.lastDate("2026.12.02 오후 12:05"));
        assertNull(EclassParsers.lastDate("상시"));
    }
}
