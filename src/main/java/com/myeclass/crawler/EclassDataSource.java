package com.myeclass.crawler;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myeclass.config.LmsUrls;
import com.myeclass.crawler.EclassParsers.Detail;
import com.myeclass.crawler.EclassParsers.ReportPage;
import com.myeclass.crawler.EclassParsers.TodoRow;
import com.myeclass.crawler.LmsSessionClient.Page;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.model.Attachment;
import com.myeclass.model.Course;
import com.myeclass.model.ItemKind;
import com.myeclass.model.LearningItem;
import com.myeclass.model.TodoItem;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 실제 eClass를 읽는다. 할 일은 요청 한 번으로 모두 받고, 과제의 제출 여부와 상세 내용은 정규 과목만 돌며 읽는다.
 * 서버가 '지금 들어간 과목'을 세션에 기억하므로 과목에 들어간 뒤의 요청은 다른 작업과 섞이면 안 된다.
 */
public final class EclassDataSource implements LmsDataSource {
    private static final int MAX_PAGES = 5;
    /** 교수가 안내문을 고칠 수 있어 남은 과제의 상세 내용은 이 간격으로 다시 읽는다. */
    private static final Duration DETAIL_AGE = Duration.ofHours(12);

    private final LmsSessionClient client;
    private final Clock clock;
    private final ReentrantLock courseLock = new ReentrantLock(true);

    public EclassDataSource(LmsSessionClient client, Clock clock) {
        this.client = client;
        this.clock = clock;
    }

    @Override
    public LmsSnapshot fetch(LmsSnapshot previous, Consumer<String> progress)
            throws IOException, InterruptedException {
        progress.accept("과목을 확인하는 중");
        Page main = client.get(LmsUrls.MAIN);
        if (!EclassParsers.isSignedIn(main.body())) {
            throw new SessionExpiredException();
        }
        List<Course> courses = EclassParsers.courses(main.body());
        Map<String, Course> byKey =
                courses.stream().collect(Collectors.toMap(Course::id, Function.identity(), (a, b) -> a));

        progress.accept("할 일을 읽는 중");
        List<TodoRow> todos = EclassParsers.todos(client.post(LmsUrls.TODO_LIST,
                Map.of("todoKjList", "", "chk_cate", "ALL", "encoding", "utf-8")).body());

        List<String> issues = new ArrayList<>();
        Map<String, LearningItem> items = new LinkedHashMap<>();
        Map<String, Assignment> known = knownAssignments(previous);
        List<Course> regular = courses.stream().filter(Course::regular).toList();
        for (int i = 0; i < regular.size(); i++) {
            Course course = regular.get(i);
            progress.accept(course.name() + " (" + (i + 1) + "/" + regular.size() + ")");
            try {
                for (Assignment assignment : readCourse(course, known)) {
                    items.put(assignment.id(), assignment);
                }
            } catch (SessionExpiredException e) {
                throw e;
            } catch (IOException e) {
                issues.add(course.name() + "의 과제를 새로 불러오지 못했습니다.");
                known.values().stream()
                        .filter(a -> a.course().id().equals(course.id()))
                        .forEach(a -> items.put(a.id(), a));
            }
        }
        for (TodoRow row : todos) {
            Course course = byKey.get(row.courseKey());
            if (course != null) {
                LearningItem item = toItem(row, course);
                items.putIfAbsent(item.id(), item);
            }
        }
        return new LmsSnapshot(courses, List.copyOf(items.values()), issues, LocalDateTime.now(clock));
    }

    @Override
    public AssignmentDetail fetchDetail(Assignment assignment) throws IOException, InterruptedException {
        courseLock.lockInterruptibly();
        try {
            enter(assignment.course());
            return readDetail(assignment);
        } finally {
            courseLock.unlock();
        }
    }

    private List<Assignment> readCourse(Course course, Map<String, Assignment> known)
            throws IOException, InterruptedException {
        courseLock.lockInterruptibly();
        try {
            enter(course);
            List<Assignment> result = new ArrayList<>();
            for (Assignment listed : listAssignments(course)) {
                Assignment before = known.get(listed.id());
                AssignmentDetail detail = before == null ? null : before.detail();
                boolean reread = !listed.submitted() && listed.due().map(d -> d.isAfter(now())).orElse(true)
                        && (detail == null
                                || !Objects.equals(before.dueAt(), listed.dueAt())
                                || detail.fetchedAt().isBefore(now().minus(DETAIL_AGE)));
                if (reread) {
                    try {
                        detail = readDetail(listed);
                    } catch (SessionExpiredException e) {
                        throw e;
                    } catch (IOException e) {
                        // 목록은 읽었으니 상세 내용은 항목을 열 때 다시 시도한다.
                    }
                }
                result.add(listed.withDetail(detail));
            }
            return result;
        } finally {
            courseLock.unlock();
        }
    }

    private List<Assignment> listAssignments(Course course) throws IOException, InterruptedException {
        Map<String, Assignment> found = new LinkedHashMap<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            Page response = client.post(LmsUrls.REPORT_LIST, Map.of(
                    "start", page == 1 ? "" : Integer.toString(page),
                    "display", "1",
                    "SCH_VALUE", "",
                    "ud", "",
                    "ky", course.id(),
                    "encoding", "utf-8"));
            if (!response.body().contains("bbslist")) {
                throw new IOException("과제 목록을 찾지 못했습니다.");
            }
            ReportPage parsed = EclassParsers.reports(response.body(), course);
            int before = found.size();
            parsed.assignments().forEach(a -> found.putIfAbsent(a.id(), a));
            if (parsed.lastNumber() <= 1 || found.size() == before) {
                break;
            }
        }
        return List.copyOf(found.values());
    }

    private AssignmentDetail readDetail(Assignment assignment) throws IOException, InterruptedException {
        String reportId = assignment.id().substring("report:".length());
        Detail detail = EclassParsers.detail(client.get(LmsUrls.report(reportId)).body())
                .orElseThrow(() -> new IOException("과제 내용을 찾지 못했습니다."));
        List<Attachment> files = List.of();
        if (detail.contentId().isPresent()) {
            files = EclassParsers.attachments(client.post(LmsUrls.FILE_LIST, Map.of(
                    "ud", "",
                    "ky", assignment.course().id(),
                    "pf_st_flag", "2",
                    "CONTENT_SEQ", detail.contentId().get(),
                    "encoding", "utf-8")).body());
        }
        return new AssignmentDetail(detail.body(), detail.facts(), files, now());
    }

    private void enter(Course course) throws IOException, InterruptedException {
        Page response = client.post(LmsUrls.ENTER_COURSE, Map.of(
                "KJKEY", course.id(),
                "returnData", "json",
                "returnURI", LmsUrls.COURSE_HOME,
                "encoding", "utf-8"));
        JsonObject result;
        try {
            result = JsonParser.parseString(response.body().strip()).getAsJsonObject();
        } catch (RuntimeException e) {
            // 로그인이 풀리면 JSON 대신 로그인 페이지로 보내는 HTML이 온다.
            throw new SessionExpiredException();
        }
        if (!result.has("isError") || result.get("isError").getAsBoolean()) {
            throw new IOException("과목에 들어가지 못했습니다.");
        }
    }

    private static LearningItem toItem(TodoRow row, Course course) {
        var source = LmsUrls.open(row.courseKey(), row.seq(), row.category());
        return row.kind() == ItemKind.ASSIGNMENT
                ? new Assignment("report:" + row.seq(), course, row.title(), row.dueAt(), false, null, source)
                : new TodoItem(row.category() + ":" + row.courseKey() + ":" + row.seq(), course, row.kind(),
                        row.title(), row.dueAt(), source);
    }

    private static Map<String, Assignment> knownAssignments(LmsSnapshot previous) {
        Map<String, Assignment> known = new HashMap<>();
        if (previous != null) {
            for (LearningItem item : previous.items()) {
                if (item instanceof Assignment assignment) {
                    known.put(assignment.id(), assignment);
                }
            }
        }
        return known;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
