package com.myeclass.crawler;

import com.myeclass.config.LmsUrls;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail.Fact;
import com.myeclass.model.Attachment;
import com.myeclass.model.Course;
import com.myeclass.model.ItemKind;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeVisitor;

/** eClass HTML을 값으로 바꾼다. 네트워크를 쓰지 않아 저장해 둔 HTML로 시험할 수 있다. */
final class EclassParsers {
    private static final Pattern DATE =
            Pattern.compile("(\\d{4})\\.(\\d{1,2})\\.(\\d{1,2})\\s*(오전|오후)\\s*(\\d{1,2}):(\\d{2})");
    private static final Pattern GO_LECTURE =
            Pattern.compile("goLecture\\('([^']+)'\\s*,\\s*'([^']+)'\\s*,\\s*'([^']+)'\\)");
    private static final Pattern REPORT_ID = Pattern.compile("RT_SEQ=(\\d+)");
    private static final Pattern CATEGORY_PREFIX = Pattern.compile("^\\[[^\\]]{1,10}\\]\\s*");
    private static final Pattern SECTION_SUFFIX = Pattern.compile("\\s*\\(\\d{2}\\)$");
    /** 과제 첨부는 #tbody_file에 붙는다. 같은 호출의 #tbody_file2, 3은 내가 낸 파일이라 쓰지 않는다. */
    private static final Pattern CONTENT_ID = Pattern.compile(
            "CONTENT_SEQ\\s*:\\s*\"(\\w+)\"(?:(?!CONTENT_SEQ).)*?\\$\\(\"#tbody_file\"\\)", Pattern.DOTALL);
    private static final Pattern FILE_LABEL = Pattern.compile("^-?\\s*(.+?)\\s*\\(([\\d.,]+)\\s*([KMG]?)B\\)$");
    private static final Set<String> HIDDEN_FACTS = Set.of("제목", "마감일", "점수공개");

    private static final Map<String, ItemKind> CATEGORIES = Map.of(
            "report", ItemKind.ASSIGNMENT,
            "lecture_weeks", ItemKind.LECTURE,
            "project", ItemKind.PROJECT,
            "discuss", ItemKind.DISCUSSION,
            "test", ItemKind.TEST,
            "survey", ItemKind.SURVEY,
            "clicker", ItemKind.POLL);

    /** 할 일 목록의 한 줄. */
    record TodoRow(String courseKey, String seq, String category, ItemKind kind, String title, LocalDateTime dueAt) {}

    /** 과제 목록 한 쪽. lastNumber는 마지막 줄의 번호로, 1보다 크면 다음 쪽이 있다. */
    record ReportPage(List<Assignment> assignments, int lastNumber) {}

    record Detail(String body, List<Fact> facts, Optional<String> contentId) {}

    private EclassParsers() {}

    static boolean isSignedIn(String html) {
        return Jsoup.parse(html).selectFirst("a[href*=logout.acl]") != null;
    }

    static List<Course> courses(String html) {
        List<Course> courses = new ArrayList<>();
        for (Element element : Jsoup.parse(html).select("em.sub_open[kj]")) {
            // 긴 이름은 화면 글자가 "..."로 잘려 있어 title 속성에서 읽는다.
            String name = element.attr("title").replace("강의실 들어가기", "").strip();
            if (name.isEmpty()) {
                name = SECTION_SUFFIX.matcher(element.text().strip()).replaceFirst("");
            }
            courses.add(Course.ofKey(element.attr("kj"), name));
        }
        return courses;
    }

    static List<TodoRow> todos(String html) {
        List<TodoRow> rows = new ArrayList<>();
        for (Element row : Jsoup.parse(html).select("div.todo_wrap[onclick]")) {
            Matcher m = GO_LECTURE.matcher(row.attr("onclick"));
            Element title = row.selectFirst(".todo_title");
            if (!m.find() || title == null) {
                continue;
            }
            ItemKind kind = CATEGORIES.get(m.group(3));
            if (kind == null) {
                continue;
            }
            Element date = row.selectFirst("span.todo_date");
            rows.add(new TodoRow(m.group(1), m.group(2), m.group(3), kind,
                    CATEGORY_PREFIX.matcher(title.text().strip()).replaceFirst(""),
                    date == null ? null : lastDate(date.text())));
        }
        return rows;
    }

    static ReportPage reports(String html, Course course) {
        List<Assignment> assignments = new ArrayList<>();
        int lastNumber = 1;
        for (Element row : Jsoup.parse(html).select("table.bbslist tbody tr")) {
            Element link = row.selectFirst("[onclick*=RT_SEQ]");
            Element title = row.selectFirst(".subjt_top");
            if (link == null || title == null) {
                continue; // "조회할 자료가 없습니다" 줄
            }
            Matcher id = REPORT_ID.matcher(link.attr("onclick"));
            if (!id.find()) {
                continue;
            }
            Element mark = row.selectFirst("td img[title=제출], td img[alt=제출]");
            Element last = row.children().last();
            assignments.add(new Assignment("report:" + id.group(1), course, title.text().strip(),
                    last == null ? null : lastDate(last.hasAttr("title") ? last.attr("title") : last.text()),
                    mark != null, null, LmsUrls.open(course.id(), id.group(1), "report")));
            String number = row.child(0).text().strip();
            if (number.matches("\\d{1,6}")) {
                lastNumber = Integer.parseInt(number);
            }
        }
        return new ReportPage(assignments, lastNumber);
    }

    static Optional<Detail> detail(String html) {
        Document document = Jsoup.parse(html);
        Element table = document.selectFirst("table.bbsview");
        if (table == null) {
            return Optional.empty();
        }
        List<Fact> facts = new ArrayList<>();
        for (Element row : table.select("tr")) {
            Element name = row.selectFirst("th");
            Element value = row.selectFirst("td");
            if (name != null && value != null && !HIDDEN_FACTS.contains(name.text().strip())) {
                facts.add(new Fact(name.text().strip(), value.text().strip()));
            }
        }
        Element body = table.selectFirst("td.textviewer > div");
        Matcher content = CONTENT_ID.matcher(html);
        return Optional.of(new Detail(body == null ? "" : plainText(body), facts,
                content.find() ? Optional.of(content.group(1)) : Optional.empty()));
    }

    static List<Attachment> attachments(String html) {
        List<Attachment> files = new ArrayList<>();
        for (Element link : Jsoup.parse(html).select("a[href*=efile_download]")) {
            String text = link.text().strip();
            Matcher m = FILE_LABEL.matcher(text);
            files.add(m.matches()
                    ? new Attachment(m.group(1), bytes(m.group(2), m.group(3)))
                    : new Attachment(text.replaceFirst("^-\\s*", ""), -1));
        }
        return files;
    }

    /** "시작 ~ 끝"으로 적힌 시험은 끝나는 시각이 마감이다. */
    static LocalDateTime lastDate(String text) {
        Matcher m = DATE.matcher(text);
        LocalDateTime found = null;
        while (m.find()) {
            int hour = Integer.parseInt(m.group(5)) % 12 + (m.group(4).equals("오후") ? 12 : 0);
            found = LocalDateTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), hour, Integer.parseInt(m.group(6)));
        }
        return found;
    }

    private static long bytes(String amount, String unit) {
        double value = Double.parseDouble(amount.replace(",", ""));
        return Math.round(value * switch (unit) {
            case "K" -> 1024.0;
            case "M" -> 1024.0 * 1024;
            case "G" -> 1024.0 * 1024 * 1024;
            default -> 1.0;
        });
    }

    /** 문단과 줄바꿈을 살린 일반 글자로 바꾼다. */
    private static String plainText(Element root) {
        StringBuilder text = new StringBuilder();
        root.traverse(new NodeVisitor() {
            @Override
            public void head(Node node, int depth) {
                if (node instanceof TextNode textNode) {
                    text.append(textNode.text());
                } else if (node.nodeName().equals("br")) {
                    text.append('\n');
                } else if (node.nodeName().equals("li")) {
                    text.append("\n· ");
                }
            }

            @Override
            public void tail(Node node, int depth) {
                if (node instanceof Element element && element.isBlock() && depth > 0) {
                    text.append('\n');
                }
            }
        });
        return text.toString()
                .replace('\u00a0', ' ')
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" ?\\n ?", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
    }
}
