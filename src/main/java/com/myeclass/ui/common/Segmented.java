package com.myeclass.ui.common;

import com.myeclass.ui.motion.SpringValue;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;

/** 여럿 중 하나를 고르는 막대. 선택 표시가 고른 칸으로 미끄러져 간다. */
public final class Segmented<T> extends Pane {
    private static final double PADDING = 3;
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    private final List<T> values;
    private final List<Button> buttons = new ArrayList<>();
    private final HBox row = new HBox();
    private final Region thumb = new Region();
    private final SpringValue x;
    private final SpringValue width;
    private final Consumer<T> onSelect;
    private int selected = -1;
    private boolean placed;

    public Segmented(List<T> values, Function<T, String> name, Consumer<T> onSelect) {
        this.values = List.copyOf(values);
        this.onSelect = onSelect;
        getStyleClass().add("segmented");
        setMaxWidth(USE_PREF_SIZE);
        setMinHeight(USE_PREF_SIZE);
        thumb.getStyleClass().add("segmented-thumb");
        thumb.setManaged(false);
        for (int i = 0; i < values.size(); i++) {
            int index = i;
            Button button = Nodes.button(name.apply(values.get(i)), () -> choose(index), "segment");
            button.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.LEFT || e.getCode() == KeyCode.RIGHT) {
                    int next = Math.clamp(index + (e.getCode() == KeyCode.LEFT ? -1 : 1), 0, values.size() - 1);
                    buttons.get(next).requestFocus();
                    choose(next);
                    e.consume();
                }
            });
            buttons.add(button);
        }
        row.getChildren().addAll(buttons);
        row.setLayoutX(PADDING);
        row.setLayoutY(PADDING);
        getChildren().addAll(thumb, row);
        x = SpringValue.pixels(0, v -> place());
        width = SpringValue.pixels(0, v -> place());
    }

    public void select(T value) {
        int index = values.indexOf(value);
        if (index == selected) {
            return;
        }
        selected = index;
        for (int i = 0; i < buttons.size(); i++) {
            boolean on = i == index;
            buttons.get(i).pseudoClassStateChanged(SELECTED, on);
            buttons.get(i).setAccessibleText(buttons.get(i).getText() + (on ? ", 선택함" : ""));
        }
        moveThumb(placed);
    }

    private void choose(int index) {
        if (index != selected) {
            onSelect.accept(values.get(index));
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        row.autosize();
        if (selected >= 0 && buttons.get(selected).getWidth() > 0) {
            boolean moving = placed && Math.abs(x.value() - x.target()) > 0.5;
            moveThumb(moving);
            placed = true;
        }
    }

    private void moveThumb(boolean animate) {
        if (selected < 0) {
            return;
        }
        Button button = buttons.get(selected);
        if (animate) {
            x.animateTo(button.getLayoutX());
            width.animateTo(button.getWidth());
        } else {
            x.snapTo(button.getLayoutX());
            width.snapTo(button.getWidth());
        }
    }

    private void place() {
        if (x != null && width != null) {
            thumb.resizeRelocate(x.value() + row.getLayoutX(), row.getLayoutY(), width.value(), row.getHeight());
        }
    }
}
