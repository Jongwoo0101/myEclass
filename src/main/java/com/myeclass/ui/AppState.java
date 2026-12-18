package com.myeclass.ui;

import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.model.Course;
import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.storage.TaskRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** 화면이 함께 보는 상태. eClass 항목과 내 할 일을 한 목록으로 합친다. JavaFX 스레드에서만 쓴다. */
public final class AppState {
    private static final int COURSE_COLORS = 8;
    private static final int MAX_UNDO = 30;

    private final Clock clock;
    private final TaskRepository tasks;
    private final List<Runnable> listeners = new ArrayList<>();
    private final Deque<Runnable> undo = new ArrayDeque<>();
    private final Map<String, Integer> courseColors = new HashMap<>();
    private LmsSnapshot snapshot;
    private List<LearningItem> items = List.of();

    public AppState(Clock clock, TaskRepository tasks, LmsSnapshot initial) {
        this.clock = clock;
        this.tasks = tasks;
        setSnapshot(initial);
    }

    public void onChange(Runnable listener) {
        listeners.add(listener);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public List<LearningItem> items() {
        return items;
    }

    public Optional<LearningItem> find(String id) {
        return items.stream().filter(i -> i.id().equals(id)).findFirst();
    }

    /** eClass를 한 번도 읽지 못했으면 null. */
    public LmsSnapshot snapshot() {
        return snapshot;
    }

    public List<Course> courses() {
        return snapshot == null ? List.of() : snapshot.courses();
    }

    public void setSnapshot(LmsSnapshot newSnapshot) {
        snapshot = newSnapshot;
        courseColors.clear();
        for (Course course : courses()) {
            if (course.regular()) {
                courseColors.put(course.id(), courseColors.size() % COURSE_COLORS);
            }
        }
        refresh();
    }

    /** 과목마다 정해진 색. 색을 쓰는 곳에는 과목 이름이 항상 함께 나온다. */
    public String courseStyle(Course course) {
        if (course.equals(Course.PERSONAL)) {
            return "course-mine";
        }
        Integer index = courseColors.get(course.id());
        return index == null ? "course-none" : "course-" + index;
    }

    /** 글에 과목 이름이 들어 있으면 그 과목. "자료구조(01)"처럼 덧붙은 글자와 띄어쓰기는 무시한다. */
    public Optional<Course> courseIn(String text) {
        String compact = compact(text);
        return courses().stream()
                .filter(Course::regular)
                .filter(c -> compact.contains(compact(c.name())))
                .max((a, b) -> Integer.compare(a.name().length(), b.name().length()));
    }

    public void save(PersonalTask task) throws IOException {
        Optional<PersonalTask> before = tasks.find(task.id());
        tasks.save(task);
        remember(() -> restore(task.id(), before));
        refresh();
    }

    public void delete(PersonalTask task) throws IOException {
        tasks.delete(task.id());
        remember(() -> restore(task.id(), Optional.of(task)));
        refresh();
    }

    /** 내 할 일에 한 마지막 변경을 되돌린다. 되돌릴 것이 없으면 false. */
    public boolean undo() {
        Runnable action = undo.pollLast();
        if (action == null) {
            return false;
        }
        action.run();
        refresh();
        return true;
    }

    /** 시간이 흘러 '오늘'이 바뀌었을 때처럼 내용 변화 없이 다시 그린다. */
    public void refresh() {
        List<LearningItem> merged = new ArrayList<>();
        if (snapshot != null) {
            merged.addAll(snapshot.items());
        }
        merged.addAll(tasks.all());
        items = List.copyOf(merged);
        List.copyOf(listeners).forEach(Runnable::run);
    }

    private void remember(Runnable action) {
        undo.addLast(action);
        if (undo.size() > MAX_UNDO) {
            undo.removeFirst();
        }
    }

    private void restore(String id, Optional<PersonalTask> before) {
        try {
            if (before.isPresent()) {
                tasks.save(before.get());
            } else {
                tasks.delete(id);
            }
        } catch (IOException e) {
            // 메모리에서는 되돌렸고, 다음 저장 때 파일에도 반영된다.
        }
    }

    private static String compact(String text) {
        return text.replaceAll("\\s+|\\(\\d+\\)$|\\d+$", "").toLowerCase(Locale.ROOT);
    }
}
