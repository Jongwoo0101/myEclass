package com.myeclass.ui.common;

import com.myeclass.model.LearningItem;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;

/** 제목이 붙은 줄 묶음들. 다시 그려도 초점을 유지하고, 위아래 방향키로 줄 사이를 옮긴다. */
public final class RowGroups extends VBox {
    private final AppState state;
    private final Actions actions;
    private final List<ItemRow> rows = new ArrayList<>();
    private String currentId;

    public RowGroups(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        getStyleClass().add("row-groups");
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.UP) {
                moveFocus(e.getCode() == KeyCode.DOWN ? 1 : -1);
                e.consume();
            }
        });
    }

    public void begin() {
        Object focused = rows.stream().filter(RowGroups::hasFocus).map(Node::getUserData).findFirst().orElse(null);
        setUserData(focused);
        rows.clear();
        getChildren().clear();
    }

    public void add(String title, List<LearningItem> items) {
        VBox card = new VBox();
        card.getStyleClass().add("row-card");
        for (LearningItem item : items) {
            ItemRow row = new ItemRow(item, state, actions, false);
            row.setCurrent(item.id().equals(currentId));
            rows.add(row);
            card.getChildren().add(row);
        }
        Node heading = Nodes.label(title + "  " + items.size(), "group-title");
        VBox group = new VBox(6, heading, card);
        getChildren().add(group);
    }

    public void addNode(Node node) {
        getChildren().add(node);
    }

    public void end() {
        Object focused = getUserData();
        if (focused != null) {
            // 끝낸 일처럼 줄이 사라졌으면 초점을 목록에 남겨 방향키로 이어 갈 수 있게 한다.
            rows.stream().filter(r -> r.getUserData().equals(focused)).findFirst()
                    .ifPresentOrElse(Node::requestFocus, this::requestFocus);
        }
    }

    /** 오른쪽에 열려 있는 항목을 표시한다. */
    public void setCurrent(String id) {
        currentId = id;
        rows.forEach(row -> row.setCurrent(row.getUserData().equals(id)));
    }

    public void focusFirst() {
        if (!rows.isEmpty()) {
            rows.get(0).requestFocus();
        }
    }

    private void moveFocus(int step) {
        for (int i = 0; i < rows.size(); i++) {
            if (hasFocus(rows.get(i))) {
                int next = Math.clamp(i + step, 0, rows.size() - 1);
                rows.get(next).requestFocus();
                return;
            }
        }
        focusFirst();
    }

    private static boolean hasFocus(ItemRow row) {
        Node owner = row.getScene() == null ? null : row.getScene().getFocusOwner();
        while (owner != null && owner != row) {
            owner = owner.getParent();
        }
        return owner != null;
    }
}
