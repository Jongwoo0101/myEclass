package com.myeclass.ui.today;

import com.myeclass.model.DueGroup;
import com.myeclass.model.ItemQuery;
import com.myeclass.model.ItemQuery.Scope;
import com.myeclass.model.LearningItem;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.Page;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.common.RowGroups;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/** 오늘 무엇부터 해야 하는지 한눈에 보는 첫 화면. */
public final class TodayPage implements Page {
    private final AppState state;
    private final SkyHero hero;
    private final DeadlineStrip strip;
    private final RowGroups rows;
    private final ScrollPane scroll;
    private final Actions actions;

    public TodayPage(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        hero = new SkyHero(state, actions);
        strip = new DeadlineStrip(state, actions::showDay);
        rows = new RowGroups(state, actions);
        VBox content = new VBox(hero, strip, rows);
        content.getStyleClass().add("page-content");
        scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
    }

    @Override
    public Parent view() {
        return scroll;
    }

    @Override
    public void entered() {
        hero.introduce();
        scroll.setVvalue(0);
    }

    @Override
    public void setCurrent(String itemId) {
        rows.setCurrent(itemId);
    }

    @Override
    public void render() {
        double position = scroll.getVvalue();
        hero.update();
        strip.update();

        Map<DueGroup, List<LearningItem>> groups = ItemQuery.of(Scope.OPEN).group(state.items(), state.now());
        List<LearningItem> urgent = new ArrayList<>(groups.getOrDefault(DueGroup.OVERDUE, List.of()));
        urgent.addAll(groups.getOrDefault(DueGroup.TODAY, List.of()));
        List<LearningItem> week = groups.getOrDefault(DueGroup.WEEK, List.of());

        rows.begin();
        if (!urgent.isEmpty()) {
            rows.add("오늘까지", urgent);
        }
        if (!week.isEmpty()) {
            rows.add("7일 안", week);
        }
        if (urgent.isEmpty() && week.isEmpty()) {
            VBox empty = new VBox(10,
                    Nodes.label("이번 주에 할 일이 없습니다", "empty-title"),
                    Nodes.button("새 할 일 등록", () -> actions.quickAdd(null)));
            empty.setAlignment(Pos.CENTER);
            empty.getStyleClass().add("empty");
            rows.addNode(empty);
        }
        rows.end();
        scroll.setVvalue(position);
    }
}
