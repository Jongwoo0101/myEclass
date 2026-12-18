package com.myeclass.ui.quick;

import com.myeclass.model.Course;
import com.myeclass.model.PersonalTask;
import com.myeclass.model.TaskPhrase;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.SpringValue;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 어디서든 ⌘N으로 여는 등록 창. 한 줄로 적으면 날짜, 시각, 과목을 알아듣고 바로 아래에 보여 준다. */
public final class QuickAdd extends StackPane {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN);

    private final AppState state;
    private final Actions actions;
    private final TextField input = new TextField();
    private final HBox preview = new HBox(6);
    private final SpringValue presence;
    private LocalDate preset;
    private Node returnFocus;

    public QuickAdd(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        Region scrim = new Region();
        scrim.getStyleClass().add("scrim");
        scrim.setOnMousePressed(e -> close());

        input.setPromptText("내일 오후 3시 자료구조 복습");
        input.setAccessibleText("새 할 일");
        input.getStyleClass().add("quick-input");
        input.textProperty().addListener(o -> describe());
        input.setOnAction(e -> submit());

        preview.setAlignment(Pos.CENTER_LEFT);
        preview.setMinHeight(28);
        HBox presets = new HBox(6,
                Nodes.button("오늘", () -> choose(today()), "pill"),
                Nodes.button("내일", () -> choose(today().plusDays(1)), "pill"),
                Nodes.button("이번 주말", () -> choose(today().getDayOfWeek() == DayOfWeek.SUNDAY
                        ? today()
                        : today().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))), "pill"),
                Nodes.button("날짜 없음", () -> choose(null), "pill"),
                Nodes.spacer(),
                Nodes.button("등록", this::submit, "primary"));
        presets.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(12, input, preview, presets);
        panel.getStyleClass().add("quick-panel");
        panel.setMaxSize(560, USE_PREF_SIZE);
        StackPane.setAlignment(panel, Pos.TOP_CENTER);
        StackPane.setMargin(panel, new Insets(120, 24, 24, 24));
        getChildren().addAll(scrim, panel);
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                close();
                e.consume();
            }
        });
        presence = new SpringValue(0, 1.0, 0.26, 0.002, v -> {
            scrim.setOpacity(Math.clamp(v, 0, 1));
            panel.setOpacity(Math.clamp(v, 0, 1));
            panel.setScaleX(0.95 + 0.05 * v);
            panel.setScaleY(0.95 + 0.05 * v);
            panel.setTranslateY((v - 1) * 14);
            setVisible(v > 0.01);
        });
        setMouseTransparent(true);
    }

    public void open(LocalDate date) {
        returnFocus = getScene().getFocusOwner();
        preset = date;
        input.clear();
        describe();
        setMouseTransparent(false);
        setVisible(true);
        presence.animateTo(1);
        input.requestFocus();
    }

    public boolean isOpen() {
        return presence.target() == 1;
    }

    private void close() {
        setMouseTransparent(true);
        presence.animateTo(0);
        if (returnFocus != null && returnFocus.getScene() != null) {
            returnFocus.requestFocus();
        }
    }

    private void choose(LocalDate date) {
        preset = date;
        describe();
        input.requestFocus();
        input.end();
    }

    private void submit() {
        TaskPhrase phrase = TaskPhrase.parse(input.getText(), state.now(), preset);
        if (phrase.title().isBlank()) {
            input.requestFocus();
            return;
        }
        close();
        actions.add(PersonalTask.create(phrase.title(), phrase.date(), phrase.time(),
                state.courseIn(phrase.title()).orElse(null)));
    }

    private void describe() {
        TaskPhrase phrase = TaskPhrase.parse(input.getText(), state.now(), preset);
        preview.getChildren().clear();
        Label title = Nodes.label(phrase.title().isBlank() ? "제목을 적어 주세요" : phrase.title(),
                phrase.title().isBlank() ? "secondary" : "quick-title");
        title.setMinWidth(0);
        preview.getChildren().add(title);
        addToken(phrase.date() == null ? "날짜 없음" : DATE.format(phrase.date()), "token");
        if (phrase.time() != null) {
            addToken(TIME.format(phrase.time()), "token");
        }
        Optional<Course> course = state.courseIn(phrase.title());
        course.ifPresent(c -> addToken(c.name(), "token", "course-token", state.courseStyle(c)));
    }

    private void addToken(String text, String... styleClasses) {
        Label token = Nodes.label(text, styleClasses);
        token.setMinWidth(Region.USE_PREF_SIZE);
        preview.getChildren().add(token);
    }

    private LocalDate today() {
        return state.now().toLocalDate();
    }
}
