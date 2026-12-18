package com.myeclass.ui.common;

import com.myeclass.model.Course;
import com.myeclass.model.DueStatus;
import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.motion.SpringValue;
import java.time.format.DateTimeFormatter;
import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** 목록의 한 줄. 내 할 일은 왼쪽 원을 눌러 끝내고, eClass 항목은 종류 아이콘이 나온다. */
public final class ItemRow extends HBox {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");

    private final LearningItem item;
    private final Actions actions;
    private CheckCircle check;

    /** compact면 이미 날짜를 아는 곳(캘린더 옆 목록)이라 시각만 앞에 적는다. */
    public ItemRow(LearningItem item, AppState state, Actions actions, boolean compact) {
        this.item = item;
        this.actions = actions;
        getStyleClass().addAll("item-row", state.courseStyle(item.course()));
        setAlignment(Pos.CENTER_LEFT);
        setFocusTraversable(true);
        setUserData(item.id());

        DueStatus status = DueStatus.of(item, state.now());
        Label title = Nodes.label(item.title(), "row-title");
        Label meta = Nodes.label(metaText(compact), "row-meta");
        VBox text = new VBox(2, title, meta);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label badge = Nodes.label(status.badge(), "row-badge");
        badge.setMinWidth(Region.USE_PREF_SIZE);
        DueStyles.apply(badge, status.urgency());
        getChildren().addAll(leading(), text, badge);
        if (item.completed()) {
            getStyleClass().add("completed");
        }

        setAccessibleRole(AccessibleRole.BUTTON);
        setAccessibleText(status.badge() + ", " + item.title() + ", " + meta.getText());
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.isStillSincePress()) {
                requestFocus();
                actions.open(item);
            }
        });
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                actions.open(item);
                e.consume();
            } else if (e.getCode() == KeyCode.SPACE) {
                if (check != null) {
                    check.fire();
                } else {
                    actions.open(item);
                }
                e.consume();
            }
        });
    }

    public LearningItem item() {
        return item;
    }

    public void setCurrent(boolean current) {
        pseudoClassStateChanged(CURRENT, current);
    }

    @Override
    public void executeAccessibleAction(AccessibleAction action, Object... parameters) {
        if (action == AccessibleAction.FIRE) {
            actions.open(item);
        } else {
            super.executeAccessibleAction(action, parameters);
        }
    }

    private String metaText(boolean compact) {
        String course = item.course().name();
        if (compact) {
            return item.allDay() || item.dueAt() == null ? course : CLOCK.format(item.dueAt()) + " · " + course;
        }
        String kind = item.course().equals(Course.PERSONAL) ? course : course + " · " + item.kind().label();
        return kind + " · " + DueStatus.format(item);
    }

    private Node leading() {
        if (item instanceof PersonalTask task) {
            check = new CheckCircle(task.completed(), task.title(), () -> completeSoon(task));
            return check;
        }
        StackPane tile = new StackPane(Icons.of(item.kind()).node(17));
        tile.getStyleClass().add("kind-tile");
        return tile;
    }

    /** 체크 표시를 눈으로 확인할 틈을 준 뒤 줄을 접는다. 그 사이 다시 누르면 없던 일이 된다. */
    private void completeSoon(PersonalTask task) {
        boolean wanted = check.isChecked();
        PauseTransition pause = new PauseTransition(Duration.millis(420));
        pause.setOnFinished(e -> {
            if (check.isChecked() != wanted || wanted == task.completed()) {
                return;
            }
            double height = getHeight();
            setMinHeight(0);
            SpringValue collapse = new SpringValue(1, 1.0, 0.26, 0.01, v -> {
                setOpacity(Math.clamp(v, 0, 1));
                setPrefHeight(height * Math.max(0, v));
                setMaxHeight(height * Math.max(0, v));
            });
            collapse.animateTo(0, () -> actions.complete(task, wanted));
        });
        pause.play();
    }
}
