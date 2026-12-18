package com.myeclass.ui.calendar;

import com.myeclass.model.LearningItem;
import com.myeclass.ui.AppState;
import com.myeclass.ui.motion.Motion;
import com.myeclass.ui.motion.SpringValue;
import com.myeclass.ui.motion.VelocityTracker;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;

/**
 * 달을 옆으로 이어 붙인 띠. 트랙패드로 밀면 손을 그대로 따라오고, 놓으면 던진 방향의 달에서 멈춘다.
 * 움직이는 도중에 다시 넘겨도 지금 위치에서 이어진다.
 */
final class MonthPager extends Pane {
    private final AppState state;
    private final MonthGrid.Listener listener;
    private final Consumer<YearMonth> onMonthChange;
    private final YearMonth base;
    private final Map<Integer, MonthGrid> pages = new TreeMap<>();
    private final VelocityTracker velocity = new VelocityTracker();
    private final SpringValue offset;
    private Map<LocalDate, List<LearningItem>> items = Map.of();
    private LocalDate selected;
    private boolean swiping;
    private double swipeX;

    MonthPager(AppState state, YearMonth first, MonthGrid.Listener listener, Consumer<YearMonth> onMonthChange) {
        this.state = state;
        this.base = first;
        this.listener = listener;
        this.onMonthChange = onMonthChange;
        getStyleClass().add("month-pager");
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        offset = new SpringValue(0, 1.0, 0.42, 0.0005, v -> requestLayout());
        addEventHandler(ScrollEvent.ANY, this::handleScroll);
    }

    YearMonth month() {
        return base.plusMonths(Math.round(offset.target()));
    }

    void show(YearMonth month) {
        long target = (month.getYear() - base.getYear()) * 12L + month.getMonthValue() - base.getMonthValue();
        if (target == offset.target()) {
            return;
        }
        // 멀리 떨어진 달은 바로 옆에서 들어오게 해 여러 달이 휙 지나가지 않게 한다.
        if (Math.abs(target - offset.value()) > 2) {
            offset.snapTo(target - Math.signum(target - offset.value()));
        }
        offset.animateTo(target);
        onMonthChange.accept(month);
    }

    void update(Map<LocalDate, List<LearningItem>> newItems, LocalDate newSelected) {
        items = newItems;
        selected = newSelected;
        pages.values().forEach(page -> page.update(items, selected));
        requestLayout();
    }

    MonthGrid currentGrid() {
        return pages.get((int) Math.round(offset.target()));
    }

    private void handleScroll(ScrollEvent e) {
        double width = Math.max(1, getWidth());
        if (e.getEventType() == ScrollEvent.SCROLL_STARTED) {
            swiping = false;
            swipeX = 0;
            velocity.reset();
        } else if (e.getEventType() == ScrollEvent.SCROLL_FINISHED) {
            if (swiping) {
                swiping = false;
                double speed = -velocity.velocityX() / width;
                double projected = offset.value() + Motion.project(speed);
                long target = Math.round(Math.clamp(projected, Math.floor(offset.value()), Math.ceil(offset.value())));
                offset.release(target, speed, null);
                onMonthChange.accept(base.plusMonths(target));
            }
        } else if (e.getEventType() == ScrollEvent.SCROLL && !e.isInertia()
                && Math.abs(e.getDeltaX()) > Math.abs(e.getDeltaY())) {
            swiping = true;
            swipeX += e.getDeltaX();
            velocity.add(swipeX, 0);
            offset.snapTo(offset.value() - e.getDeltaX() / width);
            e.consume();
        }
    }

    @Override
    protected void layoutChildren() {
        double value = offset.value();
        int low = (int) Math.floor(value);
        int high = (int) Math.ceil(value);
        pages.entrySet().removeIf(entry -> {
            boolean gone = entry.getKey() < low || entry.getKey() > high;
            if (gone) {
                getChildren().remove(entry.getValue());
            }
            return gone;
        });
        for (int i = low; i <= high; i++) {
            MonthGrid page = pages.get(i);
            if (page == null) {
                page = new MonthGrid(base.plusMonths(i), state, listener);
                pages.put(i, page);
                getChildren().add(page);
                page.applyCss();
                page.update(items, selected);
            }
            page.resizeRelocate(Math.round((i - value) * getWidth()), 0, getWidth(), getHeight());
        }
    }
}
