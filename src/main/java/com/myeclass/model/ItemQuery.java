package com.myeclass.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 목록 조건. courseId·day가 null이면 그 조건은 적용하지 않는다.
 * 화면과 떨어진 순수 로직이라 단위 테스트로 검증한다.
 */
public record ItemQuery(Scope scope, String courseId, LocalDate day, String keyword) {

    public enum Scope {
        OPEN("전체"),
        ASSIGNMENTS("과제"),
        ACTIVITIES("강의·시험·기타"),
        PERSONAL("내 할 일"),
        DONE("완료"),
        /** 과목을 골랐을 때. 남은 일과 완료한 일을 모두 보여 준다. */
        COURSE("과목");

        private final String label;

        Scope(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        boolean accepts(LearningItem item) {
            return switch (this) {
                case OPEN -> !item.completed();
                case ASSIGNMENTS -> !item.completed() && item.kind() == ItemKind.ASSIGNMENT;
                case ACTIVITIES -> !item.completed() && item instanceof TodoItem;
                case PERSONAL -> !item.completed() && item.kind() == ItemKind.PERSONAL;
                case DONE -> item.completed();
                case COURSE -> true;
            };
        }
    }

    /** 이보다 오래된 미제출 과제는 할 수 있는 일이 없어 '할 일'에서 뺀다. 과목 화면에는 남는다. */
    private static final int OVERDUE_DAYS = 14;

    private static final Comparator<LearningItem> BY_DUE =
            Comparator.comparing(LearningItem::dueAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(LearningItem::title);

    public static ItemQuery of(Scope scope) {
        return new ItemQuery(scope, null, null, "");
    }

    public static ItemQuery ofCourse(String courseId) {
        return new ItemQuery(Scope.COURSE, courseId, null, "");
    }

    public ItemQuery withDay(LocalDate newDay) {
        return new ItemQuery(scope, courseId, newDay, keyword);
    }

    public ItemQuery withKeyword(String newKeyword) {
        return new ItemQuery(scope, courseId, day, newKeyword == null ? "" : newKeyword);
    }

    public List<LearningItem> filter(List<LearningItem> items, LocalDateTime now) {
        Comparator<LearningItem> order = scope == Scope.DONE ? BY_DUE.reversed() : BY_DUE;
        return items.stream()
                .filter(scope::accepts)
                .filter(item -> courseId == null || courseId.equals(item.course().id()))
                .filter(item -> day == null || item.due().map(d -> d.toLocalDate().equals(day)).orElse(false))
                .filter(item -> courseId != null || item.completed() || !isStale(item, now))
                .filter(this::matchesKeyword)
                .sorted(order)
                .toList();
    }

    /** 마감 구간별로 묶는다. 빈 구간은 들어가지 않는다. */
    public Map<DueGroup, List<LearningItem>> group(List<LearningItem> items, LocalDateTime now) {
        Map<DueGroup, List<LearningItem>> groups = new EnumMap<>(DueGroup.class);
        for (LearningItem item : filter(items, now)) {
            boolean separate = courseId == null && !item.completed() && !item.course().regular();
            DueGroup group = separate ? DueGroup.IRREGULAR : DueStatus.of(item, now).group();
            groups.computeIfAbsent(group, g -> new ArrayList<>()).add(item);
        }
        return groups;
    }

    /** 직접 등록한 할 일은 오래돼도 빼지 않는다. 앱이 마음대로 숨기면 잊어버릴 수 있다. */
    private static boolean isStale(LearningItem item, LocalDateTime now) {
        return item.kind() != ItemKind.PERSONAL
                && item.due().map(d -> d.isBefore(now.minusDays(OVERDUE_DAYS))).orElse(false);
    }

    /** 띄어쓴 단어가 제목·과목명·종류·본문 어딘가에 모두 있어야 한다. */
    private boolean matchesKeyword(LearningItem item) {
        if (keyword.isBlank()) {
            return true;
        }
        String text = (item.title() + " " + item.course().name() + " " + item.kind().label() + " " + item.body())
                .toLowerCase(Locale.ROOT);
        for (String word : keyword.strip().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
