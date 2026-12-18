package com.myeclass.ui.main;

import com.myeclass.model.Course;
import com.myeclass.model.ItemQuery;
import com.myeclass.model.ItemQuery.Scope;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Icons;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.SpringValue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 검색, 화면 이동, 과목 목록, 동기화 상태. 선택 표시는 고른 줄로 미끄러져 간다. */
final class Sidebar extends VBox {
    /** 사이드바에서 갈 수 있는 곳. */
    sealed interface Place {
        record Today() implements Place {}

        record Tasks() implements Place {}

        record Calendar() implements Place {}

        record Done() implements Place {}

        record OfCourse(String courseId) implements Place {}
    }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    private final AppState state;
    private final Consumer<Place> onSelect;
    private final TextField search = new TextField();
    private final VBox rows = new VBox(2);
    private final Region highlight = new Region();
    private final StackPane list = new StackPane(highlight, rows);
    private final Map<Place, Button> buttons = new HashMap<>();
    private final Label status = Nodes.label("", "sync-status");
    private final Button refresh;
    private final SpringValue highlightY;
    private Place selected = new Place.Today();
    private boolean irregularOpen;
    private boolean placed;

    Sidebar(AppState state, Consumer<Place> onSelect, Consumer<String> onSearch, Runnable onAdd, Runnable onRefresh) {
        this.state = state;
        this.onSelect = onSelect;
        getStyleClass().add("sidebar");
        setMinWidth(228);
        setPrefWidth(228);
        setMaxWidth(228);

        search.setPromptText("검색");
        search.setAccessibleText("할 일 검색");
        search.getStyleClass().add("search-input");
        search.textProperty().addListener((obs, old, text) -> onSearch.accept(text));
        search.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && !search.getText().isEmpty()) {
                search.clear();
                e.consume();
            }
        });
        Node glass = Icons.SEARCH.node(15);
        StackPane searchBox = new StackPane(search, glass);
        StackPane.setAlignment(glass, Pos.CENTER_LEFT);
        glass.getStyleClass().add("search-icon");
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        Button add = Nodes.iconButton(Icons.PLUS, "새 할 일 (⌘N)", onAdd);
        add.getStyleClass().add("add-button");
        HBox top = new HBox(8, searchBox, add);
        top.setAlignment(Pos.CENTER);
        top.getStyleClass().add("sidebar-top");

        highlight.getStyleClass().add("sidebar-highlight");
        highlight.setManaged(false);
        highlightY = SpringValue.pixels(0, v -> placeHighlight());
        list.setAlignment(Pos.TOP_LEFT);
        list.getStyleClass().add("sidebar-list");
        rows.needsLayoutProperty().addListener((obs, was, needs) -> {
            if (!needs) {
                moveHighlight(placed && highlightY.value() != highlightY.target());
            }
        });
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        refresh = Nodes.iconButton(Icons.REFRESH, "새로고침 (⌘R)", onRefresh);
        status.setMinWidth(0);
        HBox.setHgrow(status, Priority.ALWAYS);
        status.setMaxWidth(Double.MAX_VALUE);
        HBox bottom = new HBox(6, status, refresh);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.getStyleClass().add("sidebar-bottom");
        getChildren().addAll(top, scroll, bottom);
    }

    void render() {
        Node focused = getScene() == null ? null : getScene().getFocusOwner();
        Place focusedPlace = buttons.entrySet().stream()
                .filter(e -> e.getValue() == focused).map(Map.Entry::getKey).findFirst().orElse(null);
        buttons.clear();
        rows.getChildren().clear();

        long today = state.items().stream()
                .filter(i -> !i.completed())
                .filter(i -> i.due().map(d -> d.toLocalDate().equals(state.now().toLocalDate())).orElse(false))
                .count();
        addPlace(new Place.Today(), Icons.TODAY.node(18), "오늘", today);
        addPlace(new Place.Tasks(), Icons.LIST.node(18), "할 일",
                ItemQuery.of(Scope.OPEN).filter(state.items(), state.now()).size());
        addPlace(new Place.Calendar(), Icons.CALENDAR.node(18), "캘린더", 0);
        addPlace(new Place.Done(), Icons.DONE.node(18), "완료한 일", 0);

        List<Course> regular = state.courses().stream().filter(Course::regular).toList();
        List<Course> irregular = state.courses().stream().filter(c -> !c.regular()).toList();
        if (!regular.isEmpty()) {
            rows.getChildren().add(Nodes.label("과목", "sidebar-heading"));
            regular.forEach(this::addCourse);
        }
        if (!irregular.isEmpty()) {
            long open = irregular.stream().mapToLong(this::openCount).sum();
            Button toggle = Nodes.button("", () -> {
                irregularOpen = !irregularOpen;
                render();
            }, "sidebar-toggle");
            toggle.setText("비정규 과목" + (open > 0 && !irregularOpen ? "  " + open : ""));
            Node arrow = Icons.FORWARD.node(12);
            arrow.setRotate(irregularOpen ? 90 : 0);
            toggle.setGraphic(arrow);
            toggle.setAccessibleText("비정규 과목 " + (irregularOpen ? "접기" : "펼치기"));
            rows.getChildren().add(toggle);
            if (irregularOpen) {
                irregular.forEach(this::addCourse);
            }
        }
        markSelected();
        if (focusedPlace != null && buttons.containsKey(focusedPlace)) {
            buttons.get(focusedPlace).requestFocus();
        }
    }

    void select(Place place) {
        selected = place;
        if (place instanceof Place.OfCourse course && !irregularOpen && !buttons.containsKey(place)) {
            irregularOpen = true;
            render();
        }
        markSelected();
        moveHighlight(placed);
    }

    void setStatus(String text, boolean busy) {
        status.setText(text);
        refresh.setDisable(busy);
    }

    void focusSelected() {
        if (buttons.containsKey(selected)) {
            buttons.get(selected).requestFocus();
        }
    }

    boolean isSearching() {
        return !search.getText().isBlank();
    }

    void focusSearch() {
        search.requestFocus();
        search.selectAll();
    }

    void clearSearch() {
        search.clear();
    }

    private void addCourse(Course course) {
        Region dot = new Region();
        dot.getStyleClass().addAll("course-dot", state.courseStyle(course));
        StackPane box = new StackPane(dot);
        box.setMinSize(18, 18);
        box.setMaxSize(18, 18);
        addPlace(new Place.OfCourse(course.id()), box, course.name(), openCount(course));
    }

    private long openCount(Course course) {
        return ItemQuery.ofCourse(course.id()).filter(state.items(), state.now()).stream()
                .filter(i -> !i.completed() && i.due().map(d -> d.isAfter(state.now())).orElse(true))
                .count();
    }

    private void addPlace(Place place, Node icon, String name, long count) {
        Label label = Nodes.label(name, "sidebar-name");
        label.setMinWidth(0);
        Label number = Nodes.label(count > 0 ? Long.toString(count) : "", "sidebar-count");
        number.setMinWidth(Region.USE_PREF_SIZE);
        HBox graphic = new HBox(9, icon, label, Nodes.spacer(), number);
        graphic.setAlignment(Pos.CENTER_LEFT);
        Button button = Nodes.button("", () -> onSelect.accept(place), "sidebar-row");
        button.setGraphic(graphic);
        button.setMinWidth(0);
        button.setMaxWidth(Double.MAX_VALUE);
        graphic.prefWidthProperty().bind(button.widthProperty().subtract(20));
        graphic.setMaxWidth(Region.USE_PREF_SIZE);
        button.setAccessibleText(count > 0 ? name + ", 남은 항목 " + count + "개" : name);
        button.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.UP) {
                focusNeighbor(button, e.getCode() == KeyCode.DOWN ? 1 : -1);
                e.consume();
            }
        });
        buttons.put(place, button);
        rows.getChildren().add(button);
    }

    private void focusNeighbor(Button from, int step) {
        List<Node> all = rows.getChildren();
        for (int i = all.indexOf(from) + step; i >= 0 && i < all.size(); i += step) {
            if (all.get(i) instanceof Button next) {
                next.requestFocus();
                return;
            }
        }
    }

    private void markSelected() {
        buttons.forEach((place, button) -> button.pseudoClassStateChanged(SELECTED, place.equals(selected)));
        highlight.setVisible(buttons.containsKey(selected));
    }

    private void moveHighlight(boolean animate) {
        Button button = buttons.get(selected);
        if (button == null || button.getHeight() == 0) {
            return;
        }
        double target = button.getLayoutY() + rows.getLayoutY();
        if (animate) {
            highlightY.animateTo(target);
        } else {
            highlightY.snapTo(target);
        }
        placed = true;
    }

    private void placeHighlight() {
        Button button = buttons == null ? null : buttons.get(selected);
        if (button != null && highlightY != null) {
            highlight.resizeRelocate(rows.getLayoutX(), highlightY.value(), rows.getWidth(), button.getHeight());
        }
    }
}
