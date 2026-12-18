package com.myeclass.ui.calendar;

import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.model.TaskPhrase;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.Page;
import com.myeclass.ui.common.Icons;
import com.myeclass.ui.common.ItemRow;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.SpringValue;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/** 월간 캘린더. 날짜를 골라 바로 할 일을 적으면 그 칸에 나타난다. */
public final class CalendarPage implements Page {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy년 M월", Locale.KOREAN);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN);
    private static final double PANEL_WIDTH = 270;

    private final AppState state;
    private final Actions actions;
    private final Label title = Nodes.label("", "page-title");
    private final MonthPager pager;
    private final ChipDrag drag;
    private final StackPane view;
    private final Label dayTitle = Nodes.label("", "panel-title");
    private final VBox dayItems = new VBox();
    private final TextField dayInput = new TextField();
    private final SpringValue panelWidth;
    private LocalDate selected;
    private String currentId;

    public CalendarPage(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        selected = state.now().toLocalDate();

        Pane layer = new Pane();
        layer.setPickOnBounds(false);
        MonthGrid.Listener listener = new MonthGrid.Listener() {
            @Override
            public void select(LocalDate day) {
                selectDay(day);
            }

            @Override
            public void create(LocalDate day) {
                actions.quickAdd(day);
            }

            @Override
            public void open(LearningItem item) {
                actions.open(item);
            }

            @Override
            public void makeDraggable(Label chip, LearningItem item) {
                drag.install(chip, item);
            }
        };
        pager = new MonthPager(state, YearMonth.from(selected), listener, m -> title.setText(MONTH.format(m)));
        drag = new ChipDrag(layer, actions, pager::currentGrid, item -> {
            selectDay(item.dueAt().toLocalDate());
            actions.open(item);
        });
        title.setText(MONTH.format(pager.month()));

        HBox header = new HBox(6, title, Nodes.spacer(),
                Nodes.iconButton(Icons.BACK, "이전 달", () -> pager.show(pager.month().minusMonths(1))),
                Nodes.button("오늘", this::goToday),
                Nodes.iconButton(Icons.FORWARD, "다음 달", () -> pager.show(pager.month().plusMonths(1))));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("page-header");

        VBox.setVgrow(pager, Priority.ALWAYS);
        VBox month = new VBox(weekdayNames(), pager);
        month.getStyleClass().add("month-card");
        month.setFocusTraversable(true);
        month.setMinWidth(0);
        month.setAccessibleText("월간 캘린더. 방향키로 날짜를 옮기고 엔터로 할 일을 등록합니다");
        month.addEventHandler(KeyEvent.KEY_PRESSED, this::handleKey);
        HBox.setHgrow(month, Priority.ALWAYS);

        VBox panel = buildDayPanel();
        StackPane panelHost = new StackPane(panel);
        StackPane.setAlignment(panel, Pos.TOP_LEFT);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(panelHost.widthProperty());
        clip.heightProperty().bind(panelHost.heightProperty());
        panelHost.setClip(clip);
        panelWidth = SpringValue.pixels(PANEL_WIDTH, v -> {
            panelHost.setMinWidth(Math.max(0, v));
            panelHost.setMaxWidth(Math.max(0, v));
            panelHost.setOpacity(Math.clamp(v / PANEL_WIDTH, 0, 1));
        });

        HBox body = new HBox(month, panelHost);
        body.getStyleClass().add("calendar-body");
        VBox.setVgrow(body, Priority.ALWAYS);
        view = new StackPane(new VBox(header, body), layer);
    }

    @Override
    public Parent view() {
        return view;
    }

    /** 상세 화면이 열리면 자리를 내주고, 닫히면 돌아온다. */
    @Override
    public void setCurrent(String itemId) {
        currentId = itemId;
        panelWidth.animateTo(itemId == null ? PANEL_WIDTH : 0);
        fillDayPanel();
    }

    public void show(LocalDate day) {
        selected = day;
        pager.show(YearMonth.from(day));
        render();
    }

    @Override
    public void render() {
        Map<LocalDate, List<LearningItem>> byDay = new HashMap<>();
        state.items().stream()
                .filter(i -> i.dueAt() != null)
                .sorted(Comparator.comparing(LearningItem::completed).thenComparing(LearningItem::dueAt))
                .forEach(i -> byDay.computeIfAbsent(i.dueAt().toLocalDate(), d -> new ArrayList<>()).add(i));
        pager.update(byDay, selected);
        fillDayPanel();
    }

    private void selectDay(LocalDate day) {
        if (!day.equals(selected)) {
            selected = day;
            render();
        }
    }

    private void goToday() {
        show(state.now().toLocalDate());
    }

    private VBox buildDayPanel() {
        dayInput.setPromptText("이날 할 일 추가");
        dayInput.setAccessibleText("선택한 날에 할 일 추가");
        dayInput.setOnAction(e -> addFromInput());
        ScrollPane scroll = new ScrollPane(dayItems);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        Label hint = Nodes.paragraph("'오후 3시 복습'처럼 시각도 함께 적을 수 있습니다", "hint");
        VBox panel = new VBox(10, dayTitle, dayInput, hint, scroll);
        panel.getStyleClass().add("day-panel");
        panel.setMinWidth(PANEL_WIDTH);
        panel.setMaxWidth(PANEL_WIDTH);
        return panel;
    }

    private void addFromInput() {
        TaskPhrase phrase = TaskPhrase.parse(dayInput.getText(), state.now(), selected);
        if (phrase.title().isBlank()) {
            return;
        }
        dayInput.clear();
        if (!phrase.date().equals(selected)) {
            show(phrase.date());
        }
        actions.add(PersonalTask.create(phrase.title(), phrase.date(), phrase.time(),
                state.courseIn(phrase.title()).orElse(null)));
    }

    private void fillDayPanel() {
        dayTitle.setText(DAY.format(selected));
        dayItems.getChildren().clear();
        List<LearningItem> items = state.items().stream()
                .filter(i -> i.due().map(d -> d.toLocalDate().equals(selected)).orElse(false))
                .sorted(Comparator.comparing(LearningItem::completed).thenComparing(LearningItem::dueAt))
                .toList();
        for (LearningItem item : items) {
            ItemRow row = new ItemRow(item, state, actions, true);
            row.setCurrent(item.id().equals(currentId));
            dayItems.getChildren().add(row);
        }
        if (items.isEmpty()) {
            dayItems.getChildren().add(Nodes.label("마감이나 할 일이 없습니다", "secondary"));
        }
    }

    private void handleKey(KeyEvent e) {
        int days = switch (e.getCode()) {
            case LEFT -> -1;
            case RIGHT -> 1;
            case UP -> -7;
            case DOWN -> 7;
            default -> 0;
        };
        if (days != 0) {
            show(selected.plusDays(days));
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER) {
            actions.quickAdd(selected);
            e.consume();
        }
    }

    private static HBox weekdayNames() {
        HBox row = new HBox();
        row.getStyleClass().add("weekday-row");
        for (String name : List.of("일", "월", "화", "수", "목", "금", "토")) {
            Label label = Nodes.label(name, "weekday-name");
            label.setMaxWidth(Double.MAX_VALUE);
            label.setPrefWidth(Region.USE_COMPUTED_SIZE);
            label.setAlignment(Pos.CENTER_LEFT);
            StackPane cell = new StackPane(label);
            cell.setAlignment(Pos.CENTER_LEFT);
            cell.setPrefWidth(10);
            HBox.setHgrow(cell, Priority.ALWAYS);
            row.getChildren().add(cell);
        }
        return row;
    }
}
