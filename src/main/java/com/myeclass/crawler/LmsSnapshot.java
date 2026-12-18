package com.myeclass.crawler;

import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.model.Course;
import com.myeclass.model.LearningItem;
import java.time.LocalDateTime;
import java.util.List;

/** 한 번 동기화한 결과. issues에는 불러오지 못한 부분을 사용자에게 보일 문장으로 담는다. */
public record LmsSnapshot(
        List<Course> courses, List<LearningItem> items, List<String> issues, LocalDateTime fetchedAt) {

    public LmsSnapshot {
        courses = List.copyOf(courses);
        items = List.copyOf(items);
        issues = List.copyOf(issues);
    }

    public LmsSnapshot withDetail(String assignmentId, AssignmentDetail detail) {
        List<LearningItem> updated = items.stream()
                .<LearningItem>map(item -> item instanceof Assignment a && a.id().equals(assignmentId)
                        ? a.withDetail(detail)
                        : item)
                .toList();
        return new LmsSnapshot(courses, updated, issues, fetchedAt);
    }
}
