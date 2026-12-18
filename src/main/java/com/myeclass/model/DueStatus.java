package com.myeclass.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** 마감까지 남은 정도. badge는 목록의 짧은 표시, remaining은 상세 화면의 문장이다. */
public record DueStatus(DueGroup group, Urgency urgency, String badge, String remaining) {

    /** 색을 고르는 기준. 색만으로 뜻을 전하지 않도록 badge 글자가 항상 함께 나온다. */
    public enum Urgency { URGENT, SOON, NORMAL, DONE }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final int SOON_DAYS = 3;
    private static final int WEEK_DAYS = 7;

    public static DueStatus of(LearningItem item, LocalDateTime now) {
        if (item.completed()) {
            return new DueStatus(DueGroup.DONE, Urgency.DONE, "완료", "완료했습니다");
        }
        LocalDateTime due = item.dueAt();
        if (due == null) {
            return new DueStatus(DueGroup.NONE, Urgency.NORMAL, "언제든", "마감이 없습니다");
        }
        boolean past = item.allDay() ? due.toLocalDate().isBefore(now.toLocalDate()) : due.isBefore(now);
        if (past) {
            return new DueStatus(DueGroup.OVERDUE, Urgency.URGENT, "지남", "마감이 지났습니다");
        }
        // D-Day는 24시간 단위가 아니라 날짜가 바뀌는 횟수로 센다.
        long days = ChronoUnit.DAYS.between(now.toLocalDate(), due.toLocalDate());
        if (days == 0) {
            return new DueStatus(DueGroup.TODAY, Urgency.URGENT, "오늘",
                    item.allDay() ? "오늘까지입니다" : untilToday(now, due));
        }
        return new DueStatus(
                days <= WEEK_DAYS ? DueGroup.WEEK : DueGroup.LATER,
                days <= SOON_DAYS ? Urgency.SOON : Urgency.NORMAL,
                "D-" + days,
                days + "일 남았습니다");
    }

    public static String format(LearningItem item) {
        LocalDateTime due = item.dueAt();
        if (due == null) {
            return "마감 없음";
        }
        return item.allDay() ? DATE.format(due) : DATE.format(due) + " " + TIME.format(due);
    }

    private static String untilToday(LocalDateTime now, LocalDateTime due) {
        Duration left = Duration.between(now, due);
        return left.toHours() >= 1
                ? left.toHours() + "시간 남았습니다"
                : Math.max(1, left.toMinutes()) + "분 남았습니다";
    }
}
