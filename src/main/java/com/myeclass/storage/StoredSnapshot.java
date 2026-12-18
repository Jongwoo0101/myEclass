package com.myeclass.storage;

import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.model.Assignment;
import com.myeclass.model.Course;
import com.myeclass.model.LearningItem;
import com.myeclass.model.TodoItem;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 저장용 모양. 종류가 섞인 목록은 JSON으로 되돌릴 수 없어 종류별로 나눈다. */
public record StoredSnapshot(
        List<Course> courses, List<Assignment> assignments, List<TodoItem> todos, LocalDateTime fetchedAt) {

    public static StoredSnapshot of(LmsSnapshot snapshot) {
        List<Assignment> assignments = new ArrayList<>();
        List<TodoItem> todos = new ArrayList<>();
        for (LearningItem item : snapshot.items()) {
            if (item instanceof Assignment assignment) {
                assignments.add(assignment);
            } else if (item instanceof TodoItem todo) {
                todos.add(todo);
            }
        }
        return new StoredSnapshot(snapshot.courses(), assignments, todos, snapshot.fetchedAt());
    }

    public LmsSnapshot toSnapshot() {
        List<LearningItem> items = new ArrayList<>(assignments);
        items.addAll(todos);
        return new LmsSnapshot(courses, items, List.of(), fetchedAt);
    }
}
