package com.myeclass.ui.today;

import com.myeclass.model.LearningItem;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.Motion;
import com.myeclass.ui.motion.SpringValue;
import com.myeclass.ui.motion.VelocityTracker;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * 오늘 하루를 하늘로 보여 준다. 해는 실제 시각의 자리에 있고, 오늘 마감은 시간 순서대로 땅 위에 꽂힌다.
 * 하늘을 잡고 끌면 하루를 미리 넘겨 볼 수 있고, 놓으면 지금으로 돌아온다.
 */
final class SkyHero extends Pane {
    private static final double HEIGHT = 300;
    private static final double PADDING = 44;
    private static final double RADIUS = 22;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN);
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static boolean introduced;

    private final AppState state;
    private final Actions actions;
    private final Canvas canvas = new Canvas();
    private final Label date = Nodes.label("", "hero-date");
    private final Label headline = Nodes.label("", "hero-headline");
    private final Label detail = Nodes.label("", "hero-detail");
    private final Label countdownCaption = Nodes.label("", "hero-detail");
    private final HBox countdown = new HBox();
    private final List<Label> digits = new ArrayList<>();
    private final VBox left = new VBox(4, date, headline, detail);
    private final VBox right = new VBox(2, countdownCaption, countdown);
    private final List<Button> pins = new ArrayList<>();
    private final Timeline ticker = new Timeline(new KeyFrame(javafx.util.Duration.seconds(1), e -> tick()));
    private final VelocityTracker velocity = new VelocityTracker();

    private SkyModel model;
    private SkyPainter painter;
    private LocalDate paintedDate;
    private final SpringValue hour;
    private boolean dragging;
    /** 손으로 넘겨 보는 중이거나 지금으로 돌아가는 중. */
    private boolean previewing;
    private boolean following = true;
    private double grabX;
    private double grabHour;
    private long paintedMinute = -1;

    SkyHero(AppState state, Actions actions) {
        this.state = state;
        this.actions = actions;
        getStyleClass().add("hero");
        setMinHeight(HEIGHT);
        setPrefHeight(HEIGHT);
        setMaxHeight(HEIGHT);
        setMinWidth(420);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        clip.setArcWidth(RADIUS * 2);
        clip.setArcHeight(RADIUS * 2);
        setClip(clip);

        left.setMouseTransparent(true);
        right.setMouseTransparent(true);
        right.setAlignment(Pos.TOP_RIGHT);
        countdown.setAlignment(Pos.BASELINE_RIGHT);
        getChildren().addAll(canvas, left, right);
        loadSky(state.now().toLocalDate());
        hour = new SpringValue(currentHour(), 1.0, 0.55, 0.002, v -> paint());
        setUpDragging();

        ticker.setCycleCount(Animation.INDEFINITE);
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) {
                ticker.stop();
            } else {
                ticker.play();
                tick();
            }
        });
        widthProperty().addListener(o -> paint());
    }

    /** 앱을 켠 뒤 처음 한 번, 해가 아침부터 지금 자리까지 떠오른다. */
    void introduce() {
        if (introduced || Motion.reduced()) {
            introduced = true;
            return;
        }
        introduced = true;
        following = false;
        double now = currentHour();
        hour.snapTo(Math.max(0, now - 9));
        hour.tune(1.0, 1.5).animateTo(now, () -> {
            following = true;
            hour.tune(1.0, 0.55);
        });
    }

    void update() {
        getChildren().removeAll(pins);
        pins.clear();
        Map<LocalTime, List<LearningItem>> byTime = new TreeMap<>();
        for (LearningItem item : dueToday()) {
            if (!item.allDay()) {
                byTime.computeIfAbsent(item.dueAt().toLocalTime(), t -> new ArrayList<>()).add(item);
            }
        }
        byTime.forEach((time, items) -> pins.add(buildPin(time, items)));
        getChildren().addAll(pins);
        tick();
        requestLayout();
    }

    private Button buildPin(LocalTime time, List<LearningItem> items) {
        String text = CLOCK.format(time) + (items.size() > 1 ? "  " + items.size() + "개" : "");
        Button pin = Nodes.button(text, () -> actions.open(items.get(0)), "hero-pin");
        String names = String.join("\n", items.stream().map(LearningItem::title).toList());
        pin.setTooltip(new Tooltip(names));
        pin.setAccessibleText(CLOCK.format(time) + " 마감, " + names.replace("\n", ", "));
        pin.setUserData(time);
        return pin;
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        right.autosize();
        right.relocate(width - 28 - right.getWidth(), 24);
        left.resizeRelocate(28, 24, Math.max(120, width - 28 - 40 - right.getWidth() - 28), left.prefHeight(-1));
        // 시각이 가까운 핀은 겹치지 않게 왼쪽으로 밀어 한 줄에 세운다.
        double limit = width - 14;
        for (int i = pins.size() - 1; i >= 0; i--) {
            Button pin = pins.get(i);
            pin.autosize();
            LocalTime time = (LocalTime) pin.getUserData();
            double center = painter.x(time.toSecondOfDay() / 3600.0, width, PADDING);
            double x = Math.max(14, Math.min(center - pin.getWidth() / 2, limit - pin.getWidth()));
            pin.relocate(x, HEIGHT - pin.getHeight() - 14);
            limit = x - 6;
        }
    }

    private void setUpDragging() {
        setCursor(Cursor.OPEN_HAND);
        setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY) {
                return;
            }
            setCursor(Cursor.CLOSED_HAND);
            grabX = e.getX();
            grabHour = hour.value(); // 돌아가는 중에 다시 잡아도 보이는 자리에서 이어진다
            velocity.reset();
            velocity.add(e.getX(), 0);
        });
        setOnMouseDragged(e -> {
            if (!dragging && Math.abs(e.getX() - grabX) < 4) {
                return;
            }
            dragging = true;
            previewing = true;
            following = false;
            velocity.add(e.getX(), 0);
            double wanted = grabHour + (e.getX() - grabX) / hourWidth();
            hour.snapTo(Math.clamp(wanted, 0, 23.98));
        });
        setOnMouseReleased(e -> {
            setCursor(Cursor.OPEN_HAND);
            if (dragging) {
                dragging = false;
                hour.release(currentHour(), velocity.velocityX() / hourWidth(), () -> {
                    previewing = false;
                    following = true;
                    describeNow(state.now());
                });
            }
        });
    }

    private double hourWidth() {
        return Math.max(1, (getWidth() - 2 * PADDING) / 24);
    }

    private void tick() {
        LocalDateTime now = state.now();
        if (!now.toLocalDate().equals(paintedDate)) {
            loadSky(now.toLocalDate());
        }
        long minute = now.toLocalTime().toSecondOfDay() / 60;
        if (following && minute != paintedMinute) {
            paintedMinute = minute;
            hour.snapTo(currentHour());
        }
        if (!previewing) {
            describeNow(now);
        }
    }

    private void loadSky(LocalDate day) {
        paintedDate = day;
        model = new SkyModel(day);
        painter = new SkyPainter(model, 0.80, 0.47);
    }

    private double currentHour() {
        return state.now().toLocalTime().toSecondOfDay() / 3600.0;
    }

    private void paint() {
        double width = getWidth();
        if (width <= 0 || painter == null || hour == null) {
            return;
        }
        if (canvas.getWidth() != width || canvas.getHeight() != HEIGHT) {
            canvas.setWidth(width);
            canvas.setHeight(HEIGHT);
        }
        double shown = Math.clamp(hour.value(), 0, 23.99);
        painter.paint(canvas.getGraphicsContext2D(), width, HEIGHT, shown, PADDING, true);
        if (previewing) {
            describePreview(shown);
        }
    }

    private void describeNow(LocalDateTime now) {
        date.setText(DATE.format(now));
        List<LearningItem> open = dueToday().stream().filter(i -> !isPast(i, now)).toList();
        List<LearningItem> upcoming = open.isEmpty() ? upcoming(now) : open;
        headline.setText(open.isEmpty() ? "오늘 마감은 없습니다" : "오늘 마감 " + open.size() + "개");
        LearningItem next = upcoming.stream().filter(i -> !i.allDay()).findFirst().orElse(null);
        if (next == null) {
            detail.setText(open.isEmpty() ? "예정된 마감도 없습니다" : open.get(0).title());
            countdownCaption.setText("");
            showDigits("");
            return;
        }
        detail.setText(open.isEmpty() ? "다음은 " + next.title() : next.title());
        Duration left = Duration.between(now, next.dueAt());
        countdownCaption.setText(open.isEmpty() ? "다음 마감까지" : "남은 시간");
        showDigits(left.toDays() > 0
                ? "%d일 %02d:%02d".formatted(left.toDays(), left.toHoursPart(), left.toMinutesPart())
                : "%02d:%02d:%02d".formatted(left.toHours(), left.toMinutesPart(), left.toSecondsPart()));
    }

    /** 끌어서 넘겨 보는 동안 그 시각의 상황을 알려 준다. */
    private void describePreview(double shown) {
        LocalTime time = LocalTime.ofSecondOfDay((long) (shown * 3600));
        LocalDateTime at = state.now().toLocalDate().atTime(time);
        long left = dueToday().stream().filter(i -> !isPast(i, at)).count();
        headline.setText(left == 0 ? "모든 마감이 지나갑니다" : "마감 " + left + "개가 남습니다");
        dueToday().stream().filter(i -> !i.allDay() && !isPast(i, at)).findFirst().ifPresentOrElse(
                next -> detail.setText("다음은 " + next.title()),
                () -> detail.setText(""));
        countdownCaption.setText("이 시각에는");
        showDigits(CLOCK.format(time));
    }

    private List<LearningItem> dueToday() {
        LocalDate today = state.now().toLocalDate();
        return state.items().stream()
                .filter(i -> !i.completed())
                .filter(i -> i.due().map(d -> d.toLocalDate().equals(today)).orElse(false))
                .sorted(Comparator.comparing(LearningItem::dueAt))
                .toList();
    }

    private List<LearningItem> upcoming(LocalDateTime now) {
        return state.items().stream()
                .filter(i -> !i.completed() && i.course().regular())
                .filter(i -> i.due().map(d -> d.isAfter(now)).orElse(false))
                .sorted(Comparator.comparing(LearningItem::dueAt))
                .toList();
    }

    private static boolean isPast(LearningItem item, LocalDateTime at) {
        return !item.allDay() && item.dueAt().isBefore(at);
    }

    /** 숫자 칸의 폭을 고정해 초가 바뀔 때 글자가 흔들리지 않게 한다. */
    private void showDigits(String text) {
        while (digits.size() < text.length()) {
            Label digit = Nodes.label("", "hero-digit");
            digit.fontProperty().addListener(o -> fixWidth(digit));
            digits.add(digit);
            countdown.getChildren().add(digit);
        }
        for (int i = 0; i < digits.size(); i++) {
            Label digit = digits.get(i);
            boolean used = i < text.length();
            digit.setManaged(used);
            digit.setVisible(used);
            if (used) {
                char c = text.charAt(i);
                digit.setText(String.valueOf(c));
                fixWidth(digit);
            }
        }
        countdown.setAccessibleText(text);
    }

    private static void fixWidth(Label digit) {
        boolean number = !digit.getText().isEmpty() && Character.isDigit(digit.getText().charAt(0));
        digit.setMinWidth(number ? digit.getFont().getSize() * 0.62 : USE_PREF_SIZE);
    }
}
