package com.myeclass.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.myeclass.config.LmsUrls;
import com.myeclass.model.DueStatus.Urgency;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class DueStatusTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 18, 16, 0);

    private static DueStatus at(LocalDateTime due, boolean completed) {
        Course course = new Course("c", "과목", true);
        return DueStatus.of(new Assignment("1", course, "제목", due, completed, null, LmsUrls.MAIN), NOW);
    }

    private static PersonalTask allDay(LocalDate date) {
        return new PersonalTask("p", Course.PERSONAL, "할 일", date, null, "", false);
    }

    @Test
    void 날짜가_바뀌면_24시간이_안_남아도_하루로_센다() {
        assertEquals("D-1", at(LocalDateTime.of(2026, 12, 19, 0, 10), false).badge());
    }

    @Test
    void 오늘_마감은_남은_시간을_알려_준다() {
        DueStatus status = at(LocalDateTime.of(2026, 12, 18, 23, 59), false);
        assertEquals("7시간 남았습니다", status.remaining());
        assertEquals(Urgency.URGENT, status.urgency());
    }

    @Test
    void 오늘이라도_시각이_지났으면_지난_마감이다() {
        assertEquals(DueGroup.OVERDUE, at(LocalDateTime.of(2026, 12, 18, 15, 59), false).group());
    }

    @Test
    void 완료한_항목은_마감이_지나도_완료로_나온다() {
        assertEquals(DueGroup.DONE, at(LocalDateTime.of(2026, 12, 1, 0, 0), true).group());
    }

    @Test
    void 이레까지는_7일_안이고_여드레부터는_그_이후다() {
        assertEquals(DueGroup.WEEK, at(NOW.plusDays(7), false).group());
        assertEquals(DueGroup.LATER, at(NOW.plusDays(8), false).group());
    }

    @Test
    void 해가_바뀌어도_날짜_수가_맞는다() {
        assertEquals("D-15", at(LocalDateTime.of(2027, 1, 2, 12, 0), false).badge());
    }

    @Test
    void 날짜만_정한_할_일은_시각_없이_보여_준다() {
        assertEquals("12월 18일 (금)", DueStatus.format(allDay(NOW.toLocalDate())));
        assertEquals("오늘까지입니다", DueStatus.of(allDay(NOW.toLocalDate()), NOW).remaining());
        assertEquals(DueGroup.OVERDUE, DueStatus.of(allDay(NOW.toLocalDate().minusDays(1)), NOW).group());
    }

    @Test
    void 마감이_없으면_따로_묶는다() {
        assertEquals(DueGroup.NONE, DueStatus.of(allDay(null), NOW).group());
        assertEquals(List.of("마감 없음"), List.of(DueStatus.format(allDay(null))));
    }
}
