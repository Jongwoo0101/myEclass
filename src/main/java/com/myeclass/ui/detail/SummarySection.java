package com.myeclass.ui.detail;

import com.myeclass.ai.CachingSummarizer;
import com.myeclass.ai.SummaryOutcome;
import com.myeclass.config.ApiKey;
import com.myeclass.config.LmsUrls;
import com.myeclass.model.Assignment;
import com.myeclass.model.SummaryResult;
import com.myeclass.ui.BrowserLauncher;
import com.myeclass.ui.UiTasks;
import com.myeclass.ui.common.Nodes;
import java.util.List;
import java.util.Set;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * 과제 AI 요약. 무료 사용량을 아끼고 내용을 멋대로 밖으로 보내지 않도록, 버튼을 눌렀을 때만 요청한다.
 * 한 번 만든 요약은 저장해 두고 바로 보여 준다.
 */
final class SummarySection extends VBox {
    private final Assignment assignment;
    private final CachingSummarizer summarizer;
    private final ApiKey apiKey;
    private final BrowserLauncher browser;
    private final VBox content = new VBox(12);
    private Thread task;

    SummarySection(
            Assignment assignment, CachingSummarizer summarizer, ApiKey apiKey, BrowserLauncher browser) {
        super(10);
        this.assignment = assignment;
        this.summarizer = summarizer;
        this.apiKey = apiKey;
        this.browser = browser;
        getStyleClass().add("section");
        getChildren().addAll(Nodes.paragraph("AI 요약", "section-title"), content);
        summarizer.cached(assignment).ifPresentOrElse(
                stored -> showSummary(stored.summary(), stored.checked()), () -> showStart(""));
    }

    void cancel() {
        if (task != null) {
            task.interrupt();
        }
    }

    private void showStart(String problem) {
        content.getChildren().clear();
        if (assignment.body().isBlank()) {
            content.getChildren().add(Nodes.paragraph("안내문이 없는 과제라 요약할 내용이 없습니다.", "secondary"));
            return;
        }
        if (!problem.isEmpty()) {
            content.getChildren().add(Nodes.paragraph(problem, "error-text"));
        }
        content.getChildren().addAll(
                Nodes.paragraph("해야 할 일, 제출 방법, 주의할 점과 실행 순서를 정리합니다. 과제 안내문이 Groq로 전송됩니다.", "secondary"),
                Nodes.button(problem.isEmpty() ? "요약하기" : "다시 시도", this::request));
    }

    private void request() {
        requestFocus(); // 누른 버튼이 사라져도 초점이 검색 칸으로 튀지 않게 한다
        content.getChildren().setAll(Nodes.paragraph("안내문을 읽고 있습니다…", "secondary"));
        task = UiTasks.run(() -> summarizer.summarize(assignment), outcome -> {
            switch (outcome) {
                case SummaryOutcome.Ready ready -> showSummary(ready.summary(), Set.of());
                case SummaryOutcome.NeedsKey needsKey -> showKeyForm(needsKey.reason());
                case SummaryOutcome.Failed failed -> showStart(failed.reason());
            }
        }, error -> showStart("요약을 만들지 못했습니다."));
    }

    private void showSummary(SummaryResult summary, Set<Integer> checked) {
        content.getChildren().setAll(
                block("해야 할 일", summary.requirements()),
                block("제출", List.of(summary.submission())));
        if (!summary.cautions().isEmpty()) {
            content.getChildren().add(block("주의할 점", summary.cautions()));
        }
        if (!summary.checklist().isEmpty()) {
            VBox steps = new VBox(9, Nodes.paragraph("순서대로 하기", "block-title"));
            for (int i = 0; i < summary.checklist().size(); i++) {
                int index = i;
                CheckBox step = new CheckBox(summary.checklist().get(i));
                step.setWrapText(true);
                step.setSelected(checked.contains(i));
                step.selectedProperty().addListener((obs, was, on) ->
                        Thread.ofVirtual().start(() -> summarizer.setChecked(assignment, index, on)));
                steps.getChildren().add(step);
            }
            content.getChildren().add(steps);
        }
        content.getChildren().add(Nodes.paragraph("AI가 만든 요약입니다. 제출 전에 원문을 확인하세요.", "hint"));
    }

    private void showKeyForm(String problem) {
        PasswordField field = new PasswordField();
        field.setPromptText("gsk_로 시작하는 키");
        field.setAccessibleText("Groq API 키");
        HBox.setHgrow(field, Priority.ALWAYS);
        Label error = Nodes.paragraph(problem, "error-text");
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.managedProperty());
        Button save = Nodes.button("연결", () -> {}, "primary");
        Runnable submit = () -> {
            String key = field.getText().strip();
            if (!ApiKey.looksValid(key)) {
                error.setText("Groq 키는 gsk_로 시작합니다. 발급 화면에서 전체를 복사했는지 확인하세요.");
                return;
            }
            save.setDisable(true);
            UiTasks.run(() -> {
                apiKey.save(key);
                return true;
            }, saved -> request(), e -> {
                save.setDisable(false);
                error.setText(e.getMessage());
            });
        };
        save.setOnAction(e -> submit.run());
        field.setOnAction(e -> submit.run());
        content.getChildren().setAll(
                Nodes.paragraph("무료 Groq 키를 한 번만 연결하면 됩니다. 카드 등록은 필요 없고, 키는 macOS 키체인에만 저장합니다.",
                        "secondary"),
                new HBox(8, field, save),
                error,
                Nodes.button("키 발급 페이지 열기", () -> UiTasks.run(() -> {
                    browser.open(LmsUrls.GROQ_KEYS);
                    return true;
                }, opened -> {}, e -> error.setText(e.getMessage()))));
        field.requestFocus();
    }

    private static VBox block(String name, List<String> lines) {
        VBox box = new VBox(5, Nodes.paragraph(name, "block-title"));
        lines.forEach(line -> box.getChildren().add(Nodes.paragraph(line, "body-text")));
        return box;
    }
}
