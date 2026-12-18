package com.myeclass.ui.login;

import com.myeclass.auth.Credentials;
import com.myeclass.auth.LoginResult;
import com.myeclass.auth.LoginService;
import com.myeclass.ui.UiTasks;
import com.myeclass.ui.common.Nodes;
import com.myeclass.ui.motion.SpringValue;
import com.myeclass.ui.today.SkyModel;
import com.myeclass.ui.today.SkyPainter;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 지금 하늘을 배경으로 한 로그인 화면. */
public final class LoginView extends StackPane {
    private final LoginService loginService;
    private final Clock clock;
    private final Runnable onSuccess;

    private final Canvas sky = new Canvas();
    private final TextField studentId = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label error = Nodes.paragraph("", "error-text");
    private final Button submit = new Button();
    private final BooleanProperty busy = new SimpleBooleanProperty(false);

    /** onOffline이 null이면 저장된 내용이 없다는 뜻이라 버튼을 보여 주지 않는다. */
    public LoginView(LoginService loginService, Clock clock, Runnable onSuccess, Runnable onOffline, Runnable onDemo) {
        this.loginService = loginService;
        this.clock = clock;
        this.onSuccess = onSuccess;
        getStyleClass().add("login");
        sky.setManaged(false);
        VBox card = buildCard(onOffline, onDemo);
        getChildren().addAll(sky, card);
        SpringValue entry = new SpringValue(0, 1.0, 0.5, 0.002, v -> {
            card.setOpacity(Math.clamp(v, 0, 1));
            card.setTranslateY((1 - v) * 24);
        });
        Platform.runLater(() -> {
            entry.animateTo(1);
            studentId.requestFocus();
        });
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        double width = getWidth();
        double height = getHeight();
        if (width > 0 && height > 0 && (sky.getWidth() != width || sky.getHeight() != height)) {
            sky.setWidth(width);
            sky.setHeight(height);
            LocalDateTime now = LocalDateTime.now(clock);
            new SkyPainter(new SkyModel(now.toLocalDate()), 0.84, 0.3).paint(sky.getGraphicsContext2D(), width,
                    height, now.toLocalTime().toSecondOfDay() / 3600.0, width * 0.06, true);
        }
    }

    private VBox buildCard(Runnable onOffline, Runnable onDemo) {
        Label title = Nodes.label("myEclass", "login-title");
        Label subtitle = Nodes.paragraph("한국공학대학교 포털 계정으로 로그인하세요", "secondary");

        Label idLabel = Nodes.label("학번", "field-label");
        idLabel.setLabelFor(studentId);
        Label passwordLabel = Nodes.label("비밀번호", "field-label");
        passwordLabel.setLabelFor(password);
        studentId.disableProperty().bind(busy);
        password.disableProperty().bind(busy);

        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.managedProperty());

        submit.textProperty().bind(Bindings.when(busy).then("로그인 중…").otherwise("로그인"));
        submit.getStyleClass().add("primary");
        submit.setDefaultButton(true);
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.disableProperty().bind(busy
                .or(Bindings.createBooleanBinding(() -> studentId.getText().isBlank(), studentId.textProperty()))
                .or(password.textProperty().isEmpty()));
        submit.setOnAction(e -> login());

        Label privacy = Nodes.paragraph("비밀번호는 학교 로그인에만 쓰고 저장하지 않습니다.", "hint");
        HBox others = new HBox(8);
        others.setAlignment(Pos.CENTER_LEFT);
        if (onOffline != null) {
            others.getChildren().add(Nodes.button("저장된 내용 보기", onOffline));
        }
        others.getChildren().add(Nodes.button("예시로 둘러보기", onDemo));
        others.disableProperty().bind(busy);

        VBox card = new VBox(16, new VBox(4, title, subtitle), new VBox(6, idLabel, studentId),
                new VBox(6, passwordLabel, password), error, submit, privacy, others);
        card.getStyleClass().add("login-card");
        card.setMaxSize(380, USE_PREF_SIZE);
        return card;
    }

    private void login() {
        char[] typed = password.getText().toCharArray();
        Credentials credentials = new Credentials(studentId.getText(), typed);
        Arrays.fill(typed, '\0');
        error.setText("");
        busy.set(true);
        UiTasks.run(
                () -> {
                    try (credentials) {
                        return loginService.login(credentials);
                    }
                },
                this::showResult,
                e -> showResult(new LoginResult.Unavailable("예상하지 못한 문제가 생겼습니다. 다시 시도하세요.")));
    }

    private void showResult(LoginResult result) {
        busy.set(false);
        password.clear();
        switch (result) {
            case LoginResult.Success ok -> {
                studentId.clear();
                onSuccess.run();
            }
            case LoginResult.Rejected rejected -> showError(rejected.schoolMessage().isBlank()
                    ? "학번이나 비밀번호가 맞지 않습니다. 비밀번호를 다시 입력하세요."
                    : "학교 안내: " + rejected.schoolMessage());
            case LoginResult.Unavailable down -> showError(down.reason());
        }
    }

    private void showError(String message) {
        error.setText(message);
        password.requestFocus();
    }
}
