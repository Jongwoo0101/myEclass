package com.myeclass.ui.list;

import com.myeclass.model.Course;
import com.myeclass.model.DueGroup;
import com.myeclass.model.ItemQuery;
import com.myeclass.model.ItemQuery.Scope;
import com.myeclass.model.LearningItem;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.Page;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.common.RowGroups;
import com.myeclass.ui.common.Segmented;
import java.util.List;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** 마감 구간별 목록. 전체 할 일, 과목별, 완료, 검색 결과를 모두 이 화면이 보여 준다. */
public final class ListPage implements Page {
    private static final List<Scope> SEGMENTS =
            List.of(Scope.OPEN, Scope.ASSIGNMENTS, Scope.ACTIVITIES, Scope.PERSONAL);

    private final AppState state;
    private final Actions actions;
    private final Region courseDot = new Region();
    private final Label title = Nodes.label("", "page-title");
    private final Label subtitle = Nodes.label("", "secondary");
    private final Segmented<Scope> segments;
    private final RowGroups rows;
    private final ScrollPane scroll;
    private final VBox view;
    private ItemQuery query = ItemQuery.of(Scope.OPEN);

    public ListPage(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        segments = new Segmented<>(SEGMENTS, Scope::label, scope -> {
            query = ItemQuery.of(scope).withKeyword(query.keyword());
            render();
        });
        segments.managedProperty().bind(segments.visibleProperty());
        courseDot.getStyleClass().add("course-dot-large");
        courseDot.managedProperty().bind(courseDot.visibleProperty());
        HBox heading = new HBox(10, courseDot, title);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(4, heading, subtitle, segments);
        VBox.setMargin(segments, new Insets(10, 0, 0, 0));
        header.getStyleClass().add("page-header");
        header.setMinHeight(Region.USE_PREF_SIZE);

        rows = new RowGroups(state, actions);
        VBox content = new VBox(rows);
        content.getStyleClass().addAll("page-content", "below-header");
        scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        view = new VBox(header, scroll);
    }

    @Override
    public Parent view() {
        return view;
    }

    public void show(ItemQuery newQuery) {
        query = newQuery.withKeyword(query.keyword());
        scroll.setVvalue(0);
    }

    public void setKeyword(String keyword) {
        query = query.withKeyword(keyword);
    }

    @Override
    public void entered() {
        scroll.setVvalue(0);
    }

    public void focusFirst() {
        rows.focusFirst();
    }

    @Override
    public void setCurrent(String itemId) {
        rows.setCurrent(itemId);
    }

    @Override
    public void render() {
        double position = scroll.getVvalue();
        Course course = state.courses().stream()
                .filter(c -> c.id().equals(query.courseId())).findFirst().orElse(null);
        List<LearningItem> matched = query.filter(state.items(), state.now());
        long open = matched.stream().filter(i -> !i.completed()).count();

        title.setText(course != null ? course.name() : query.scope() == Scope.DONE ? "완료한 일" : "할 일");
        subtitle.setText(query.scope() == Scope.DONE ? matched.size() + "개를 끝냈습니다" : "남은 항목 " + open + "개");
        courseDot.setVisible(course != null);
        courseDot.getStyleClass().setAll("course-dot-large", course == null ? "course-none" : state.courseStyle(course));
        segments.setVisible(SEGMENTS.contains(query.scope()));
        if (segments.isVisible()) {
            segments.select(query.scope());
        }

        rows.begin();
        Map<DueGroup, List<LearningItem>> groups = query.group(state.items(), state.now());
        groups.forEach((group, items) -> rows.add(group.label(), items));
        if (groups.isEmpty()) {
            rows.addNode(emptyMessage());
        }
        rows.end();
        scroll.setVvalue(position);
    }

    private VBox emptyMessage() {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("empty");
        if (!query.keyword().isBlank()) {
            box.getChildren().add(Nodes.label("'" + query.keyword().strip() + "'에 맞는 항목이 없습니다", "empty-title"));
        } else if (query.scope() == Scope.DONE) {
            box.getChildren().add(Nodes.label("아직 끝낸 일이 없습니다", "empty-title"));
        } else if (query.scope() == Scope.COURSE) {
            box.getChildren().add(Nodes.label("이 과목에는 과제나 할 일이 없습니다", "empty-title"));
        } else {
            box.getChildren().addAll(
                    Nodes.label("남은 일이 없습니다", "empty-title"),
                    Nodes.button("새 할 일 등록", () -> actions.quickAdd(null)));
        }
        return box;
    }
}
