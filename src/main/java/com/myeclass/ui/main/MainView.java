package com.myeclass.ui.main;

import com.myeclass.ai.CachingSummarizer;
import com.myeclass.config.ApiKey;
import com.myeclass.config.Settings;
import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.crawler.SessionExpiredException;
import com.myeclass.model.Assignment;
import com.myeclass.model.ItemQuery;
import com.myeclass.model.ItemQuery.Scope;
import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import com.myeclass.storage.JsonFile;
import com.myeclass.sync.SyncService;
import com.myeclass.ui.Actions;
import com.myeclass.ui.AppState;
import com.myeclass.ui.BrowserLauncher;
import com.myeclass.ui.Page;
import com.myeclass.ui.UiTasks;
import com.myeclass.ui.calendar.CalendarPage;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.common.Toast;
import com.myeclass.ui.detail.Inspector;
import com.myeclass.ui.list.ListPage;
import com.myeclass.ui.main.Sidebar.Place;
import com.myeclass.ui.motion.SpringValue;
import com.myeclass.ui.quick.QuickAdd;
import com.myeclass.ui.today.TodayPage;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** 로그인한 뒤의 전체 화면. 화면 전환, 동기화 결과, 할 일 변경을 한곳에서 처리한다. */
public final class MainView extends BorderPane implements Actions, SyncService.Listener {
    /** 화면이 쓰는 기능 모음. online이 false면 저장된 내용만 보여 준다. */
    public record Services(
            AppState state, SyncService sync, CachingSummarizer summarizer, ApiKey apiKey, BrowserLauncher browser,
            JsonFile<Settings> settings, boolean online) {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("M월 d일 a h:mm", Locale.KOREAN);
    private static final double BASE_FONT = 13;
    private static final double MIN_FONT = 12;
    private static final double MAX_FONT = 19;

    private final Services services;
    private final AppState state;
    private final Runnable onLogin;
    private final Runnable onLogout;

    private final Sidebar sidebar;
    private final TodayPage today;
    private final ListPage list;
    private final CalendarPage calendar;
    private final Inspector inspector;
    private final QuickAdd quickAdd;
    private final Toast toast;
    private final StackPane pageHost = new StackPane();
    private final SpringValue pageEntry;
    private final Label bannerText = Nodes.paragraph("");
    private final Button bannerAction = Nodes.button("다시 로그인", () -> {});
    private final HBox banner = new HBox(12, bannerText, bannerAction);
    private final Timeline clock = new Timeline(new KeyFrame(Duration.seconds(20), e -> refreshIfTimeMatters()));

    private Place place = new Place.Today();
    private Place beforeSearch;
    private Page page;
    private Settings settings;
    private double fontSize = BASE_FONT;
    private double entryFrom;
    private String timeSignature = "";

    public MainView(Services services, Runnable onLogin, Runnable onLogout) {
        this.services = services;
        this.state = services.state();
        this.onLogin = onLogin;
        this.onLogout = onLogout;
        this.settings = services.settings().read().orElse(Settings.DEFAULT);

        sidebar = new Sidebar(state, this::go, this::search, () -> quickAdd(null), this::refresh);
        today = new TodayPage(state, this);
        list = new ListPage(state, this);
        calendar = new CalendarPage(state, this);
        inspector = new Inspector(
                state, this, services.summarizer(), services.apiKey(), services.browser(), this::closeInspector);
        quickAdd = new QuickAdd(state, this);
        toast = new Toast(this::undo);
        pageEntry = new SpringValue(1, 1.0, 0.34, 0.002, v -> {
            if (page != null) {
                page.view().setOpacity(Math.clamp(v, 0, 1));
                page.view().setTranslateY((1 - v) * entryFrom);
            }
        });

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(pageHost.widthProperty());
        clip.heightProperty().bind(pageHost.heightProperty());
        pageHost.setClip(clip);
        pageHost.setMinWidth(0);
        VBox.setVgrow(pageHost, Priority.ALWAYS);
        banner.getStyleClass().add("banner");
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setMinHeight(USE_PREF_SIZE);
        HBox.setHgrow(bannerText, Priority.ALWAYS);
        bannerText.setMaxWidth(Double.MAX_VALUE);
        banner.managedProperty().bind(banner.visibleProperty());
        bannerAction.managedProperty().bind(bannerAction.visibleProperty());
        bannerAction.setOnAction(e -> onLogin.run());
        hideBanner();

        VBox center = new VBox(banner, pageHost);
        center.setMinWidth(0);
        HBox.setHgrow(center, Priority.ALWAYS);
        HBox body = new HBox(sidebar, center, inspector);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 26, 0));
        getStyleClass().add("main");
        setTop(buildMenuBar());
        setCenter(new StackPane(body, toast, quickAdd));

        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && !quickAdd.isOpen() && inspector.current() != null
                    && !(e.getTarget() instanceof TextInputControl)) {
                closeInspector();
                e.consume();
            }
        });
        state.onChange(this::render);
        clock.setCycleCount(Animation.INDEFINITE);
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) {
                clock.stop();
            } else {
                clock.play();
            }
        });

        sidebar.render();
        go(place);
        startSync();
        Platform.runLater(sidebar::focusSelected);
    }

    // ---- 화면 이동 ----

    private void go(Place target) {
        if (beforeSearch != null && !(target instanceof Place.Tasks)) {
            beforeSearch = null;
            sidebar.clearSearch();
        }
        Page next = switch (target) {
            case Place.Today t -> today;
            case Place.Calendar c -> calendar;
            case Place.Tasks t -> list(ItemQuery.of(Scope.OPEN));
            case Place.Done d -> list(ItemQuery.of(Scope.DONE));
            case Place.OfCourse c -> list(ItemQuery.ofCourse(c.courseId()));
        };
        boolean moved = page == null || !target.equals(place);
        // 사이드바에서 아래에 있는 화면은 아래에서, 위에 있는 화면은 위에서 들어온다.
        entryFrom = order(target) >= order(place) ? 18 : -18;
        place = target;
        page = next;
        sidebar.select(target);
        page.render();
        page.setCurrent(inspector.current() == null ? null : inspector.current().id());
        if (moved) {
            pageHost.getChildren().setAll(page.view());
            pageEntry.snapTo(0);
            pageEntry.animateTo(1);
            page.entered();
            if (beforeSearch == null && !sidebar.isSearching()) {
                Platform.runLater(sidebar::focusSelected);
            }
        }
    }

    private Page list(ItemQuery query) {
        list.show(query);
        return list;
    }

    private static int order(Place place) {
        return switch (place) {
            case Place.Today t -> 0;
            case Place.Tasks t -> 1;
            case Place.Calendar c -> 2;
            case Place.Done d -> 3;
            case Place.OfCourse c -> 4;
        };
    }

    /** 어느 화면에서든 검색하면 목록으로 가고, 지우면 있던 곳으로 돌아온다. */
    private void search(String keyword) {
        list.setKeyword(keyword);
        if (keyword.isBlank()) {
            if (beforeSearch != null) {
                Place back = beforeSearch;
                beforeSearch = null;
                go(back);
            }
        } else if (beforeSearch == null) {
            Place origin = place;
            go(new Place.Tasks());
            beforeSearch = origin;
        } else {
            list.render();
        }
    }

    private void render() {
        sidebar.render();
        page.render();
        if (inspector.current() != null) {
            state.find(inspector.current().id()).ifPresentOrElse(inspector::show, this::closeInspector);
        }
    }

    private void refreshIfTimeMatters() {
        LocalDateTime now = state.now();
        long passed = state.items().stream()
                .filter(i -> !i.completed() && i.due().map(d -> d.isBefore(now)).orElse(false)).count();
        String signature = now.toLocalDate() + "/" + passed;
        if (!signature.equals(timeSignature)) {
            boolean first = timeSignature.isEmpty();
            timeSignature = signature;
            if (!first) {
                state.refresh();
            }
        }
    }

    // ---- Actions ----

    @Override
    public void open(LearningItem item) {
        inspector.show(item);
        page.setCurrent(item.id());
        if (item instanceof Assignment assignment && assignment.detail() == null) {
            loadDetail(assignment);
        }
    }

    private void closeInspector() {
        Node owner = getScene() == null ? null : getScene().getFocusOwner();
        while (owner != null && owner != inspector) {
            owner = owner.getParent();
        }
        if (owner == inspector) {
            page.view().requestFocus();
        }
        inspector.show(null);
        page.setCurrent(null);
    }

    private void loadDetail(Assignment assignment) {
        if (!services.online()) {
            inspector.showLoadError(assignment.id(), "로그인하면 과제 내용을 불러올 수 있습니다.", onLogin);
            return;
        }
        UiTasks.run(() -> services.sync().loadDetail(assignment), detail -> {
            if (services.sync().current() != null) {
                state.setSnapshot(services.sync().current());
            }
        }, error -> {
            if (error instanceof SessionExpiredException) {
                onSessionExpired();
            }
            inspector.showLoadError(assignment.id(), "과제 내용을 불러오지 못했습니다.", () -> open(assignment));
        });
    }

    @Override
    public void openInBrowser(LearningItem item) {
        if (item.sourceUrl() == null) {
            return;
        }
        UiTasks.run(() -> {
            services.browser().open(item.sourceUrl());
            return true;
        }, opened -> {}, error -> toast.show(error.getMessage(), false));
    }

    @Override
    public void add(PersonalTask task) {
        change(() -> state.save(task), "'" + shorten(task.title()) + "' 등록함");
    }

    @Override
    public void update(PersonalTask task) {
        change(() -> state.save(task), null);
    }

    @Override
    public void complete(PersonalTask task, boolean completed) {
        change(() -> state.save(task.withCompleted(completed)), completed ? "완료했습니다" : "다시 할 일로 옮겼습니다");
    }

    @Override
    public void move(PersonalTask task, LocalDate date) {
        change(() -> state.save(task.withDate(date)),
                date.getMonthValue() + "월 " + date.getDayOfMonth() + "일로 옮겼습니다");
    }

    @Override
    public void delete(PersonalTask task) {
        closeInspector();
        change(() -> state.delete(task), "'" + shorten(task.title()) + "' 삭제함");
    }

    @Override
    public void quickAdd(LocalDate date) {
        if (!quickAdd.isOpen()) {
            quickAdd.open(date);
        }
    }

    @Override
    public void showDay(LocalDate date) {
        go(new Place.Calendar());
        calendar.show(date);
    }

    @Override
    public void notify(String message) {
        toast.show(message, false);
    }

    private interface Change {
        void apply() throws IOException;
    }

    private void change(Change change, String message) {
        try {
            change.apply();
            if (message != null) {
                toast.show(message, true);
            }
        } catch (IOException e) {
            state.refresh();
            toast.show("저장하지 못했습니다. 저장 공간을 확인하세요.", false);
        }
    }

    private void undo() {
        // 글을 쓰는 중이면 할 일이 아니라 글자 입력을 되돌린다.
        if (getScene().getFocusOwner() instanceof TextInputControl input && input.isUndoable()) {
            input.undo();
            return;
        }
        if (state.undo()) {
            toast.show("되돌렸습니다", false);
        }
    }

    private static String shorten(String title) {
        return title.length() > 24 ? title.substring(0, 23) + "…" : title;
    }

    // ---- 동기화 ----

    private void startSync() {
        services.sync().setListener(this);
        if (services.online()) {
            services.sync().setInterval(settings.syncMinutes());
            refresh();
        } else {
            showStatus();
            showBanner("저장된 내용을 보고 있습니다. 새 내용을 받으려면 로그인하세요.", true, "로그인");
        }
    }

    private void refresh() {
        if (!services.online()) {
            onLogin.run();
            return;
        }
        sidebar.setStatus("eClass를 읽는 중…", true);
        services.sync().sync();
    }

    @Override
    public void onProgress(String message) {
        Platform.runLater(() -> sidebar.setStatus(message, true));
    }

    @Override
    public void onUpdated(LmsSnapshot snapshot) {
        Platform.runLater(() -> {
            if (snapshot.issues().isEmpty()) {
                hideBanner();
            } else {
                showBanner(String.join("\n", snapshot.issues()) + "\n잠시 뒤 새로고침해 보세요.", false, "");
            }
            boolean first = state.snapshot() == null;
            state.setSnapshot(snapshot);
            showStatus();
            if (first) {
                Platform.runLater(sidebar::focusSelected);
            }
        });
    }

    @Override
    public void onSessionExpired() {
        Platform.runLater(() -> {
            services.sync().setInterval(0);
            showStatus();
            showBanner("eClass 로그인이 풀렸습니다. 지금은 저장된 내용을 보여 줍니다.", true, "다시 로그인");
        });
    }

    @Override
    public void onFailed(String message) {
        Platform.runLater(() -> {
            showStatus();
            showBanner(message, false, "");
        });
    }

    private void showStatus() {
        LmsSnapshot snapshot = state.snapshot();
        if (snapshot == null) {
            sidebar.setStatus("아직 동기화하지 않음", false);
            return;
        }
        LocalDateTime at = snapshot.fetchedAt();
        boolean sameDay = at.toLocalDate().equals(state.now().toLocalDate());
        sidebar.setStatus((sameDay ? TIME : DATE_TIME).format(at) + " 동기화", false);
    }

    private void showBanner(String text, boolean action, String actionName) {
        bannerText.setText(text);
        bannerAction.setText(actionName);
        bannerAction.setVisible(action);
        banner.setVisible(true);
    }

    private void hideBanner() {
        banner.setVisible(false);
    }

    // ---- 메뉴 ----

    private MenuBar buildMenuBar() {
        Menu file = new Menu("파일", null,
                item("새 할 일", "Shortcut+N", () -> quickAdd(null)),
                item("eClass에서 열기", "Shortcut+O", () -> {
                    if (inspector.current() != null) {
                        openInBrowser(inspector.current());
                    }
                }),
                new SeparatorMenuItem(),
                item("새로고침", "Shortcut+R", this::refresh),
                buildIntervalMenu(),
                new SeparatorMenuItem(),
                item("로그아웃", null, onLogout));
        Menu edit = new Menu("편집", null,
                item("실행 취소", "Shortcut+Z", this::undo),
                item("검색", "Shortcut+F", sidebar::focusSearch));
        Menu view = new Menu("보기", null,
                item("오늘", "Shortcut+1", () -> go(new Place.Today())),
                item("할 일", "Shortcut+2", () -> go(new Place.Tasks())),
                item("캘린더", "Shortcut+3", () -> go(new Place.Calendar())),
                item("완료한 일", "Shortcut+4", () -> go(new Place.Done())),
                new SeparatorMenuItem(),
                item("사이드바 보기/가리기", "Shortcut+Alt+S", () -> {
                    sidebar.setVisible(!sidebar.isVisible());
                    sidebar.setManaged(sidebar.isVisible());
                }),
                new SeparatorMenuItem(),
                item("글자 크게", "Shortcut+EQUALS", () -> setFontSize(fontSize + 1)),
                item("글자 작게", "Shortcut+MINUS", () -> setFontSize(fontSize - 1)),
                item("글자 원래 크기", "Shortcut+0", () -> setFontSize(BASE_FONT)));
        MenuBar bar = new MenuBar(file, edit, view);
        bar.setUseSystemMenuBar(true);
        return bar;
    }

    private Menu buildIntervalMenu() {
        Menu menu = new Menu("자동 동기화");
        ToggleGroup group = new ToggleGroup();
        for (int minutes : new int[] {15, 30, 60, 0}) {
            RadioMenuItem option = new RadioMenuItem(minutes == 0 ? "끄기" : minutes + "분마다");
            option.setToggleGroup(group);
            option.setSelected(settings.syncMinutes() == minutes);
            option.setOnAction(e -> {
                settings = settings.withSyncMinutes(minutes);
                if (services.online()) {
                    services.sync().setInterval(minutes);
                }
                try {
                    services.settings().write(settings);
                } catch (IOException error) {
                    toast.show("설정을 저장하지 못했습니다.", false);
                }
            });
            menu.getItems().add(option);
        }
        return menu;
    }

    private static MenuItem item(String name, String shortcut, Runnable action) {
        MenuItem item = new MenuItem(name);
        if (shortcut != null) {
            item.setAccelerator(KeyCombination.valueOf(shortcut));
        }
        item.setOnAction(e -> action.run());
        return item;
    }

    private void setFontSize(double size) {
        fontSize = Math.clamp(size, MIN_FONT, MAX_FONT);
        setStyle("-fx-font-size: " + fontSize + "px;");
    }

    /** 로그아웃하거나 로그인 화면으로 돌아갈 때 부른다. */
    public void dispose() {
        clock.stop();
        services.sync().stop();
    }
}
