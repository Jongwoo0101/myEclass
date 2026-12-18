package com.myeclass.ui.detail;

import com.myeclass.ai.CachingSummarizer;
import com.myeclass.config.ApiKey;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.model.AssignmentDetail.Fact;
import com.myeclass.model.Attachment;
import com.myeclass.model.DueStatus;
import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.model.TodoItem;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.BrowserLauncher;
import com.myeclass.ui.common.DueStyles;
import com.myeclass.ui.common.Icons;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.SpringValue;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/** 오른쪽에서 밀려 들어오는 상세 화면. 닫으면 왔던 길로 나간다. */
public final class Inspector extends Pane {
    private static final double WIDTH = 390;

    private final AppState state;
    private final Actions actions;
    private final CachingSummarizer summarizer;
    private final ApiKey apiKey;
    private final BrowserLauncher browser;
    private final VBox content = new VBox();
    private final ScrollPane scroll = new ScrollPane(content);
    private final VBox panel;
    private final SpringValue open;
    private LearningItem current;
    private SummarySection summary;
    private TaskEditor editor;

    public Inspector(
            AppState state, Actions actions, CachingSummarizer summarizer, ApiKey apiKey, BrowserLauncher browser,
            Runnable onClose) {
        this.state = state;
        this.actions = actions;
        this.summarizer = summarizer;
        this.apiKey = apiKey;
        this.browser = browser;
        Button close = Nodes.iconButton(Icons.CLOSE, "상세 화면 닫기", onClose);
        HBox bar = new HBox(Nodes.spacer(), close);
        bar.getStyleClass().add("inspector-bar");
        content.getStyleClass().add("inspector-content");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        panel = new VBox(bar, scroll);
        panel.getStyleClass().add("inspector");
        getChildren().add(panel);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        open = SpringValue.pixels(0, v -> {
            double width = Math.max(0, v);
            setMinWidth(width);
            setPrefWidth(width);
            setMaxWidth(width);
            setVisible(width > 0.5);
        });
    }

    public LearningItem current() {
        return current;
    }

    /** null이면 닫는다. */
    public void show(LearningItem item) {
        if (editor != null && (item == null || !item.id().equals(current.id()))) {
            TaskEditor leaving = editor;
            editor = null;
            leaving.commit();
        }
        if (item == null) {
            current = null;
            open.animateTo(0, () -> content.getChildren().clear());
            return;
        }
        open.animateTo(WIDTH);
        if (item.equals(current) && !content.getChildren().isEmpty()) {
            return; // 같은 내용이면 읽던 위치를 유지한다
        }
        boolean sameItem = current != null && current.id().equals(item.id()) && !content.getChildren().isEmpty();
        current = item;
        if (sameItem && editor != null && item instanceof PersonalTask task) {
            editor.show(task);
            return;
        }
        rebuild(item);
        if (!sameItem) {
            scroll.setVvalue(0);
        }
    }

    private void rebuild(LearningItem item) {
        if (summary != null) {
            summary.cancel();
            summary = null;
        }
        editor = null;
        content.getChildren().clear();
        if (item instanceof PersonalTask task) {
            editor = new TaskEditor(task, state, actions);
            content.getChildren().add(editor);
            return;
        }

        Label course = Nodes.label(item.course().name(), "token", "course-token", state.courseStyle(item.course()));
        Label kind = Nodes.label(item.kind().label(), "secondary");
        kind.setMinWidth(Region.USE_PREF_SIZE);
        HBox tags = new HBox(8, course, kind);
        tags.setAlignment(Pos.CENTER_LEFT);
        Label title = Nodes.paragraph(item.title(), "detail-title");
        DueStatus status = DueStatus.of(item, state.now());
        Label due = Nodes.paragraph(item.dueAt() == null
                ? status.remaining()
                : DueStatus.format(item) + " 마감 · " + status.remaining(), "detail-due");
        DueStyles.apply(due, status.urgency());
        Button source = Nodes.button("eClass에서 열기", () -> actions.openInBrowser(item), "primary");
        content.getChildren().add(new VBox(8, tags, title, due, source));

        if (item instanceof Assignment assignment) {
            showAssignment(assignment);
        } else if (item instanceof TodoItem) {
            VBox section = section("내용");
            section.getChildren().add(Nodes.paragraph("자세한 내용은 eClass에서 확인할 수 있습니다.", "secondary"));
            content.getChildren().add(section);
        }
    }

    private void showAssignment(Assignment assignment) {
        AssignmentDetail detail = assignment.detail();
        if (detail == null) {
            VBox section = section("내용");
            section.getChildren().add(Nodes.paragraph("eClass에서 내용을 불러오는 중…", "secondary"));
            content.getChildren().add(section);
            return;
        }
        summary = new SummarySection(assignment, summarizer, apiKey, browser);
        content.getChildren().add(summary);

        VBox body = section("내용");
        body.getChildren().add(detail.body().isBlank()
                ? Nodes.paragraph("안내문 없이 올라온 과제입니다.", "secondary")
                : Nodes.paragraph(detail.body(), "body-text"));
        content.getChildren().add(body);

        if (!detail.attachments().isEmpty()) {
            VBox files = section("첨부파일");
            for (Attachment file : detail.attachments()) {
                Label name = Nodes.label(file.name());
                name.setMinWidth(0);
                Label size = Nodes.label(file.sizeLabel(), "secondary");
                size.setMinWidth(Region.USE_PREF_SIZE);
                HBox row = new HBox(8, Icons.FILE.node(16), name, Nodes.spacer(), size);
                row.setAlignment(Pos.CENTER_LEFT);
                files.getChildren().add(row);
            }
            files.getChildren().add(Nodes.paragraph("파일은 eClass에서 내려받을 수 있습니다", "hint"));
            content.getChildren().add(files);
        }
        if (!detail.facts().isEmpty()) {
            VBox facts = section("정보");
            for (Fact fact : detail.facts()) {
                Label name = Nodes.label(fact.name(), "secondary");
                name.setMinWidth(76);
                Label value = Nodes.paragraph(fact.value());
                HBox.setHgrow(value, Priority.ALWAYS);
                facts.getChildren().add(new HBox(8, name, value));
            }
            content.getChildren().add(facts);
        }
    }

    /** 상세 내용을 불러오지 못했을 때. 다른 항목으로 넘어갔으면 무시한다. */
    public void showLoadError(String itemId, String message, Runnable retry) {
        if (current == null || !Objects.equals(current.id(), itemId)
                || !(current instanceof Assignment a) || a.detail() != null) {
            return;
        }
        VBox section = section("내용");
        section.getChildren().addAll(Nodes.paragraph(message, "error-text"), Nodes.button("다시 시도", retry));
        content.getChildren().remove(1, content.getChildren().size());
        content.getChildren().add(section);
    }

    @Override
    protected void layoutChildren() {
        panel.resizeRelocate(0, 0, WIDTH, getHeight());
    }

    private static VBox section(String name) {
        VBox box = new VBox(10, Nodes.paragraph(name, "section-title"));
        box.getStyleClass().add("section");
        return box;
    }
}
