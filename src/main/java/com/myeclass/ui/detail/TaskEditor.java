package com.myeclass.ui.detail;

import com.myeclass.model.PersonalTask;
import com.myeclass.model.TaskPhrase;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Nodes;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** 내 할 일 고치기. 칸을 벗어나거나 엔터를 누르면 저장하므로 저장 버튼이 없다. */
final class TaskEditor extends VBox {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AppState state;
    private final Actions actions;
    private final TextField title = new TextField();
    private final TextField when = new TextField();
    private final TextArea note = new TextArea();
    private final Label whenHint = Nodes.paragraph("", "hint");
    private final Button complete;
    private PersonalTask task;

    TaskEditor(PersonalTask initial, AppState state, Actions actions) {
        super(14);
        this.state = state;
        this.actions = actions;
        title.getStyleClass().add("title-input");
        title.setAccessibleText("할 일 제목");
        when.setPromptText("예: 내일 오후 3시");
        when.setAccessibleText("날짜와 시각");
        note.setPromptText("메모");
        note.setAccessibleText("메모");
        note.setWrapText(true);
        note.setPrefRowCount(6);
        for (TextField field : new TextField[] {title, when}) {
            field.setOnAction(e -> commit());
        }
        when.textProperty().addListener((obs, old, text) -> {
            if (when.isFocused()) {
                describeWhen();
            }
        });
        title.focusedProperty().addListener((obs, was, focused) -> commitWhenLeft(focused));
        when.focusedProperty().addListener((obs, was, focused) -> commitWhenLeft(focused));
        note.focusedProperty().addListener((obs, was, focused) -> commitWhenLeft(focused));
        note.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && e.isShortcutDown()) {
                commit();
            }
        });
        complete = Nodes.button("", () -> actions.complete(task, !task.completed()), "primary");
        getChildren().addAll(
                title,
                new VBox(6, Nodes.label("언제", "field-label"), when, whenHint),
                new VBox(6, Nodes.label("메모", "field-label"), note),
                new HBox(8, complete, Nodes.button("삭제", () -> actions.delete(task))));
        show(initial);
    }

    /** 밖에서 바뀐 값을 반영하되, 지금 입력 중인 칸은 건드리지 않는다. */
    void show(PersonalTask updated) {
        task = updated;
        if (!title.isFocused()) {
            title.setText(updated.title());
        }
        if (!when.isFocused()) {
            when.setText(scheduleText(updated));
            whenHint.setText(updated.date() == null ? "비워 두면 날짜 없이 보관합니다" : "캘린더에서 끌어서 옮길 수도 있습니다");
        }
        if (!note.isFocused()) {
            note.setText(updated.note());
        }
        complete.setText(updated.completed() ? "다시 할 일로" : "완료");
    }

    /** 다른 항목으로 넘어가거나 닫을 때 입력 중이던 내용을 저장한다. */
    void commit() {
        PersonalTask changed = task;
        if (!title.getText().isBlank()) {
            changed = changed.withText(title.getText().strip(), note.getText());
        } else {
            changed = changed.withText(task.title(), note.getText());
        }
        String text = when.getText().strip();
        if (text.isEmpty()) {
            changed = changed.withSchedule(null, null);
        } else if (!text.equals(scheduleText(task))) {
            TaskPhrase phrase = TaskPhrase.parse(text, state.now(), task.date());
            if (phrase.title().isEmpty() && phrase.date() != null) {
                changed = changed.withSchedule(phrase.date(), phrase.time());
            } else {
                whenHint.setText("'12월 24일 15:00'이나 '금요일'처럼 적어 주세요");
                return;
            }
        }
        if (!changed.equals(task)) {
            task = changed;
            actions.update(changed);
        }
    }

    private void commitWhenLeft(boolean focused) {
        if (!focused) {
            commit();
        }
    }

    private void describeWhen() {
        TaskPhrase phrase = TaskPhrase.parse(when.getText(), state.now(), null);
        if (when.getText().isBlank()) {
            whenHint.setText("비워 두면 날짜 없이 보관합니다");
        } else if (phrase.date() != null && phrase.title().isEmpty()) {
            whenHint.setText(DateTimeFormatter.ofPattern("yyyy년 M월 d일 EEEE", Locale.KOREAN).format(phrase.date())
                    + (phrase.time() == null ? "" : " " + TIME.format(phrase.time())) + "로 정합니다");
        } else {
            whenHint.setText("'12월 24일 15:00'이나 '금요일'처럼 적어 주세요");
        }
    }

    private static String scheduleText(PersonalTask task) {
        if (task.date() == null) {
            return "";
        }
        return DATE.format(task.date()) + (task.time() == null ? "" : " " + TIME.format(task.time()));
    }
}
