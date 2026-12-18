package com.myeclass.crawler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.myeclass.Fixtures;
import com.myeclass.model.Assignment;
import com.myeclass.model.LearningItem;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class EclassDataSourceTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-18T07:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final String LIST = "/ilos/st/course/report_list.acl";

    private static FakeLms school() {
        return new FakeLms()
                .page("/ilos/main/main_form.acl", Fixtures.html("main"))
                .page("/ilos/mp/todo_list.acl", Fixtures.html("todo_list"))
                .page("/ilos/st/course/eclass_room2.acl", "\r\n{\"isError\" : false, \"returnURL\" : \"/x\"}\r\n")
                .page(LIST + "#A20260TEST00101", Fixtures.html("report_list"))
                .page(LIST + "#A20260TEST00201", Fixtures.html("report_list_empty"))
                .page("/ilos/st/course/report_view_form.acl", Fixtures.html("report_view"))
                .page("/ilos/co/efile_list.acl", Fixtures.html("file_list"));
    }

    private static LmsSnapshot fetch(FakeLms lms, LmsSnapshot previous) throws Exception {
        return new EclassDataSource(lms, CLOCK).fetch(previous, message -> {});
    }

    private static Assignment assignment(LmsSnapshot snapshot, String id) {
        return (Assignment) snapshot.items().stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void 할_일과_과제_목록에_함께_있는_과제는_하나로_합친다() throws Exception {
        LmsSnapshot result = fetch(school(), null);
        assertEquals(List.of("report:9000001", "report:9000000", "lecture_weeks:A20260TEST00201:12",
                "test:N20260TEST00301:1"), result.items().stream().map(LearningItem::id).toList());
        assertTrue(result.issues().isEmpty());
    }

    @Test
    void 남은_과제만_상세_내용을_미리_읽는다() throws Exception {
        FakeLms lms = school();
        LmsSnapshot result = fetch(lms, null);
        assertEquals(2, assignment(result, "report:9000001").detail().attachments().size());
        assertEquals(null, assignment(result, "report:9000000").detail());
        assertEquals(1, lms.requests.stream().filter(r -> r.endsWith("report_view_form.acl")).count());
    }

    @Test
    void 이미_읽은_상세_내용은_다시_요청하지_않는다() throws Exception {
        LmsSnapshot first = fetch(school(), null);
        FakeLms lms = school();
        LmsSnapshot second = fetch(lms, first);
        assertNotNull(assignment(second, "report:9000001").detail());
        assertEquals(0, lms.requests.stream().filter(r -> r.endsWith("report_view_form.acl")).count());
    }

    @Test
    void 한_과목이_실패하면_예전_내용을_두고_알린다() throws Exception {
        LmsSnapshot first = fetch(school(), null);
        LmsSnapshot second = fetch(school().page(LIST + "#A20260TEST00101", "<p>점검 중</p>"), first);
        assertEquals(List.of("운영체제의 과제를 새로 불러오지 못했습니다."), second.issues());
        assertTrue(assignment(second, "report:9000000").submitted());
    }

    @Test
    void 비정규_과목에는_들어가지_않는다() throws Exception {
        FakeLms lms = school();
        fetch(lms, null);
        assertTrue(lms.forms.stream().noneMatch(f -> "N20260TEST00301".equals(f.get("KJKEY"))));
    }

    @Test
    void 로그인이_풀렸으면_알린다() {
        FakeLms lms = school().page("/ilos/main/main_form.acl", Fixtures.html("sso_login"));
        assertThrows(SessionExpiredException.class, () -> fetch(lms, null));
    }
}
