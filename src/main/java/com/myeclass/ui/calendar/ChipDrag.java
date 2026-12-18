package com.myeclass.ui.calendar;

import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.ui.Actions;
import com.myeclass.ui.motion.Motion;
import com.myeclass.ui.motion.SpringValue;
import com.myeclass.ui.motion.VelocityTracker;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.geometry.Point2D;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;

/**
 * 캘린더 막대 끌기. 내 할 일은 잡은 자리 그대로 포인터를 따라가 놓은 날로 옮겨지고,
 * eClass 마감은 조금만 끌려오다가 제자리로 돌아간다.
 */
final class ChipDrag {
    private static final double THRESHOLD = 6;

    private final Pane layer;
    private final Actions actions;
    private final Supplier<MonthGrid> grid;
    private final Consumer<LearningItem> onClick;
    private final VelocityTracker velocity = new VelocityTracker();

    private Label ghost;
    private SpringValue x;
    private SpringValue y;
    private Point2D pressed;
    private Point2D grab;
    private Point2D home;

    ChipDrag(Pane layer, Actions actions, Supplier<MonthGrid> grid, Consumer<LearningItem> onClick) {
        this.layer = layer;
        this.actions = actions;
        this.grid = grid;
        this.onClick = onClick;
    }

    void install(Label chip, LearningItem item) {
        chip.setOnMousePressed(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                pressed = new Point2D(e.getSceneX(), e.getSceneY());
            }
            e.consume(); // 칸이 먼저 선택되며 막대를 다시 그리면 끌던 막대가 사라진다
        });
        chip.setOnMouseDragged(e -> drag(chip, item, e));
        chip.setOnMouseReleased(e -> {
            if (ghost != null) {
                drop(chip, item, e);
            } else if (pressed != null) {
                onClick.accept(item);
            }
            pressed = null;
        });
        chip.setOnMouseClicked(MouseEvent::consume); // 칸의 두 번 누르기(새 할 일)로 번지지 않게 한다
    }

    private void drag(Label chip, LearningItem item, MouseEvent e) {
        if (pressed == null) {
            return;
        }
        if (ghost == null) {
            if (pressed.distance(e.getSceneX(), e.getSceneY()) < THRESHOLD) {
                return;
            }
            lift(chip, item);
        }
        velocity.add(e.getSceneX(), e.getSceneY());
        Point2D pointer = layer.sceneToLocal(e.getSceneX(), e.getSceneY());
        double nextX = pointer.getX() - grab.getX();
        double nextY = pointer.getY() - grab.getY();
        if (item instanceof PersonalTask) {
            grid.get().highlightDrop(grid.get().dayAt(e.getSceneX(), e.getSceneY()));
        } else {
            nextX = home.getX() + Motion.rubberBand(nextX - home.getX(), 60);
            nextY = home.getY() + Motion.rubberBand(nextY - home.getY(), 60);
        }
        x.snapTo(nextX);
        y.snapTo(nextY);
    }

    private void lift(Label chip, LearningItem item) {
        home = layer.sceneToLocal(chip.localToScene(0, 0));
        Point2D start = layer.sceneToLocal(pressed);
        grab = start.subtract(home);
        Label lifted = new Label(chip.getText());
        lifted.getStyleClass().setAll(chip.getStyleClass());
        lifted.getStyleClass().add("lifted");
        lifted.setMinSize(chip.getWidth(), chip.getHeight());
        lifted.setMaxSize(chip.getWidth(), chip.getHeight());
        lifted.setMouseTransparent(true);
        ghost = lifted;
        layer.getChildren().add(lifted);
        chip.setOpacity(item instanceof PersonalTask ? 0.35 : 0);
        velocity.reset();
        x = new SpringValue(home.getX(), 0.8, 0.34, 0.3, lifted::setLayoutX);
        y = new SpringValue(home.getY(), 0.8, 0.34, 0.3, lifted::setLayoutY);
    }

    private void drop(Label chip, LearningItem item, MouseEvent e) {
        Label landing = ghost;
        ghost = null;
        MonthGrid current = grid.get();
        current.highlightDrop(null);
        LocalDate day = current.dayAt(e.getSceneX(), e.getSceneY());
        boolean moved = item instanceof PersonalTask
                && day != null && !day.equals(item.dueAt().toLocalDate());
        Point2D scenePoint = moved ? current.landingPoint(day) : null;
        Point2D target = scenePoint == null ? home : layer.sceneToLocal(scenePoint);
        // 가로와 세로 속도가 다르므로 축마다 따로 이어받는다.
        x.release(target.getX(), velocity.velocityX(), null);
        y.release(target.getY(), velocity.velocityY(), null);
        SpringValue settle = new SpringValue(0, 1.0, 0.36, 0.002, v -> {});
        settle.animateTo(1, () -> {
            layer.getChildren().remove(landing);
            chip.setOpacity(1);
            if (moved) {
                actions.move((PersonalTask) item, day);
            }
        });
        if (!(item instanceof PersonalTask)) {
            actions.notify("eClass 마감일은 옮길 수 없습니다");
        }
    }
}
