package com.myeclass.ui.calendar;

import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Nodes;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.css.PseudoClass;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 한 달 치 칸. 일요일부터 시작하고, 필요한 주만큼만 줄을 만든다. */
final class MonthGrid extends Pane {
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final PseudoClass DROP = PseudoClass.getPseudoClass("drop");
    private static final double HEADER = 34;
    private static final double MIN_CHIP = 23;

    /** 캘린더 화면이 처리하는 동작. */
    interface Listener {
        void select(LocalDate day);

        void create(LocalDate day);

        void open(LearningItem item);

        /** 항목 막대를 끌 수 있게 준비한다. */
        void makeDraggable(Label chip, LearningItem item);
    }

    private final class Cell extends VBox {
        private final LocalDate day;
        private final VBox chips = new VBox(2);
        private final Label number;

        Cell(LocalDate day) {
            this.day = day;
            getStyleClass().add("day-cell");
            number = Nodes.label(Integer.toString(day.getDayOfMonth()), "day-number");
            if (!YearMonth.from(day).equals(month)) {
                getStyleClass().add("other-month");
            }
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
                getStyleClass().add("weekend");
            }
            if (day.equals(state.now().toLocalDate())) {
                getStyleClass().add("today");
            }
            StackPane circle = new StackPane(number);
            circle.getStyleClass().add("day-circle");
            circle.setMaxWidth(USE_PREF_SIZE);
            getChildren().addAll(circle, chips);
            setOnMousePressed(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    listener.select(day);
                }
            });
            setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && e.isStillSincePress()) {
                    listener.create(day);
                }
            });
        }

        void fill(List<LearningItem> items, int capacity) {
            chips.getChildren().clear();
            boolean overflow = items.size() > capacity;
            int shown = overflow ? Math.max(0, capacity - 1) : items.size();
            for (LearningItem item : items.subList(0, shown)) {
                chips.getChildren().add(chip(item));
            }
            if (overflow) {
                chips.getChildren().add(Nodes.label((items.size() - shown) + "개 더", "day-more"));
            }
        }
    }

    private final YearMonth month;
    private final AppState state;
    private final Listener listener;
    private final List<Cell> cells = new ArrayList<>();
    private final int weeks;
    private Map<LocalDate, List<LearningItem>> items = Map.of();
    private int capacity = -1;
    private double chipHeight = MIN_CHIP;

    MonthGrid(YearMonth month, AppState state, Listener listener) {
        this.month = month;
        this.state = state;
        this.listener = listener;
        getStyleClass().add("month-grid");
        LocalDate first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate last = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            cells.add(new Cell(day));
        }
        weeks = cells.size() / 7;
        getChildren().addAll(cells);
    }

    void update(Map<LocalDate, List<LearningItem>> newItems, LocalDate selected) {
        items = newItems;
        for (Cell cell : cells) {
            cell.pseudoClassStateChanged(SELECTED, cell.day.equals(selected));
        }
        if (capacity >= 0) {
            fill();
        }
    }

    LocalDate dayAt(double sceneX, double sceneY) {
        for (Cell cell : cells) {
            Point2D local = cell.sceneToLocal(sceneX, sceneY);
            if (local != null && cell.contains(local)) {
                return cell.day;
            }
        }
        return null;
    }

    void highlightDrop(LocalDate day) {
        cells.forEach(cell -> cell.pseudoClassStateChanged(DROP, cell.day.equals(day)));
    }

    /** 놓은 막대가 들어갈 자리(장면 좌표). */
    Point2D landingPoint(LocalDate day) {
        for (Cell cell : cells) {
            if (cell.day.equals(day)) {
                int index = Math.min(cell.chips.getChildren().size(), Math.max(0, capacity - 1));
                return cell.localToScene(5, HEADER + index * chipHeight);
            }
        }
        return null;
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth() / 7;
        double height = getHeight() / weeks;
        for (int i = 0; i < cells.size(); i++) {
            double x = Math.round(i % 7 * width);
            double y = Math.round(i / 7 * height);
            cells.get(i).resizeRelocate(x, y, Math.round((i % 7 + 1) * width) - x, Math.round((i / 7 + 1) * height) - y);
        }
        // 글자를 키우면 막대도 함께 커진다.
        double wanted = Math.max(MIN_CHIP, Math.ceil(cells.get(0).number.getFont().getSize() * 1.75));
        int fits = (int) Math.max(1, Math.floor((height - HEADER - 4) / wanted));
        if ((fits != capacity || wanted != chipHeight) && height > 0) {
            chipHeight = wanted;
            capacity = fits;
            fill();
        }
    }

    private void fill() {
        cells.forEach(cell -> cell.fill(items.getOrDefault(cell.day, List.of()), capacity));
    }

    private Label chip(LearningItem item) {
        boolean mine = item instanceof PersonalTask;
        Label chip = Nodes.label((item.completed() ? "✓ " : mine ? "○ " : "") + item.title(),
                "chip", state.courseStyle(item.course()));
        if (mine) {
            chip.getStyleClass().add("personal");
        }
        if (item.completed()) {
            chip.getStyleClass().add("completed");
        }
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setMinHeight(chipHeight - 2);
        chip.setPrefHeight(chipHeight - 2);
        chip.setMinWidth(Region.USE_COMPUTED_SIZE);
        chip.setAccessibleText(item.title() + ", " + item.course().name());
        listener.makeDraggable(chip, item);
        return chip;
    }
}
