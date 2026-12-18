package com.myeclass.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.myeclass.config.LmsUrls;
import com.myeclass.model.ItemQuery.Scope;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemQueryTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 18, 16, 0);
    private static final Course OS = new Course("os", "운영체제", true);
    private static final Course DB = new Course("db", "데이터베이스", true);
    private static final Course SAFETY = new Course("n", "안전교육", false);

    private static final List<LearningItem> ITEMS = List.of(
            assignment("later", OS, "스레드 보고서", NOW.plusDays(3), false),
            assignment("soon", DB, "ERD 설계", NOW.plusDays(1), false),
            assignment("done", OS, "스케줄러", NOW.minusDays(2), true),
            assignment("old", DB, "놓친 과제", NOW.minusDays(40), false),
            new TodoItem("irregular", SAFETY, ItemKind.LECTURE, "안전 강의", NOW.plusDays(1), LmsUrls.MAIN),
            new PersonalTask("my", Course.PERSONAL, "장보기", null, null, "우유", false),
            new PersonalTask("myOld", Course.PERSONAL, "반납", NOW.toLocalDate().minusDays(60), null, "", false));

    private static Assignment assignment(String id, Course course, String title, LocalDateTime due, boolean done) {
        AssignmentDetail detail = new AssignmentDetail("본문 " + title, List.of(), List.of(), NOW);
        return new Assignment(id, course, title, due, done, detail, LmsUrls.MAIN);
    }

    private static List<String> ids(ItemQuery query) {
        return query.filter(ITEMS, NOW).stream().map(LearningItem::id).toList();
    }

    @Test
    void 마감이_빠른_순서이고_마감_없는_항목은_맨_뒤다() {
        assertEquals(List.of("myOld", "soon", "irregular", "later", "my"), ids(ItemQuery.of(Scope.OPEN)));
    }

    @Test
    void 오래전에_놓친_과제는_과목_화면에만_나온다() {
        assertEquals(List.of("soon", "later"), ids(ItemQuery.of(Scope.ASSIGNMENTS)));
        assertEquals(List.of("old", "soon"), ids(ItemQuery.ofCourse("db")));
    }

    @Test
    void 직접_등록한_할_일은_오래돼도_숨기지_않는다() {
        assertEquals(List.of("myOld", "my"), ids(ItemQuery.of(Scope.PERSONAL)));
    }

    @Test
    void 날짜를_고르면_그날_마감만_남는다() {
        assertEquals(List.of("soon", "irregular"),
                ids(ItemQuery.of(Scope.OPEN).withDay(NOW.toLocalDate().plusDays(1))));
    }

    @Test
    void 검색은_대소문자를_가리지_않고_모든_단어를_찾는다() {
        assertEquals(List.of("soon"), ids(ItemQuery.of(Scope.OPEN).withKeyword("erd 데이터")));
        assertEquals(List.of("my"), ids(ItemQuery.of(Scope.OPEN).withKeyword("우유")));
        assertEquals(List.of(), ids(ItemQuery.of(Scope.OPEN).withKeyword("erd 운영")));
    }

    @Test
    void 비정규_과목은_마감과_상관없이_따로_묶는다() {
        assertEquals(
                List.of(DueGroup.OVERDUE, DueGroup.WEEK, DueGroup.NONE, DueGroup.IRREGULAR),
                List.copyOf(ItemQuery.of(Scope.OPEN).group(ITEMS, NOW).keySet()));
    }
}
