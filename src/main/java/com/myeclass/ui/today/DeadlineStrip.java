package com.myeclass.ui.today;

import com.myeclass.model.LearningItem;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Nodes;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** 앞으로 2주의 마감을 하루 한 칸으로 보여 준다. 과목 색 막대 하나가 항목 하나라서 몰린 날이 바로 보인다. */
final class DeadlineStrip extends HBox {
    private static final int DAYS = 14;
    private static final int MAX_BARS = 5;
    private static final DateTimeFormatter SPOKEN = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN);

    private final AppState state;
    private final Consumer<LocalDate> onSelectDay;

    DeadlineStrip(AppState state, Consumer<LocalDate> onSelectDay) {
        this.state = state;
        this.onSelectDay = onSelectDay;
        getStyleClass().add("strip");
    }

    void update() {
        Object focusedDay = getChildren().stream()
                .filter(Node::isFocused)
                .map(Node::getUserData)
                .findFirst()
                .orElse(null);
        getChildren().clear();
        for (int i = 0; i < DAYS; i++) {
            LocalDate day = state.now().toLocalDate().plusDays(i);
            List<LearningItem> due = state.items().stream()
                    .filter(item -> !item.completed())
                    .filter(item -> item.due().map(d -> d.toLocalDate().equals(day)).orElse(false))
                    .toList();
            Button cell = buildCell(day, due, i == 0);
            getChildren().add(cell);
            if (day.equals(focusedDay)) {
                cell.requestFocus();
            }
        }
    }

    private Button buildCell(LocalDate day, List<LearningItem> due, boolean isToday) {
        VBox bars = new VBox(3);
        bars.getStyleClass().add("strip-bars");
        bars.setAlignment(Pos.BOTTOM_CENTER);
        for (LearningItem item : due.subList(0, Math.min(MAX_BARS, due.size()))) {
            Region bar = new Region();
            bar.getStyleClass().addAll("strip-bar", state.courseStyle(item.course()));
            bars.getChildren().add(bar);
        }
        if (due.isEmpty()) {
            Region empty = new Region();
            empty.getStyleClass().add("strip-empty");
            bars.getChildren().add(empty);
        }
        Label weekday = Nodes.label(
                isToday ? "오늘" : day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN), "strip-weekday");
        Label date = Nodes.label(
                day.getDayOfMonth() == 1 ? day.getMonthValue() + "/1" : Integer.toString(day.getDayOfMonth()),
                "strip-date");
        if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date.getStyleClass().add("weekend");
        }
        VBox column = new VBox(1, bars, weekday, date);
        column.setAlignment(Pos.BOTTOM_CENTER);

        Button cell = Nodes.button("", () -> onSelectDay.accept(day), "strip-cell");
        cell.setGraphic(column);
        cell.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        cell.setUserData(day);
        if (isToday) {
            cell.getStyleClass().add("today");
        }
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setMinWidth(30);
        cell.setPrefWidth(60);
        HBox.setHgrow(cell, Priority.ALWAYS);
        cell.setAccessibleText(SPOKEN.format(day) + ", 마감 " + due.size() + "개. 캘린더에서 보기");
        return cell;
    }
}
