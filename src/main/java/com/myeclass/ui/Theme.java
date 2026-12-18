package com.myeclass.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/** 시스템의 라이트·다크 모드를 따른다. 앱 안에 따로 전환 버튼을 두지 않는다. */
public final class Theme {
    private static final String BASE = css("app.css");
    private static final String LIGHT = css("theme-light.css");
    private static final String DARK = css("theme-dark.css");
    private static final PseudoClass KEYBOARD = PseudoClass.getPseudoClass("keyboard");

    private Theme() {}

    public static void install(Scene scene, Stage stage) {
        scene.getStylesheets().setAll(BASE, LIGHT);
        refresh(scene);
        showFocusForKeyboardOnly(scene);
        // JavaFX 21에는 시스템 설정 변경 알림이 없어서, 창으로 돌아올 때마다 다시 확인한다.
        stage.focusedProperty().addListener((obs, was, focused) -> {
            if (focused) {
                refresh(scene);
            }
        });
    }

    /** 마우스로 누른 곳마다 초점 테두리가 남지 않도록, 키보드로 움직일 때만 테두리를 보여 준다. */
    private static void showFocusForKeyboardOnly(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.TAB || e.getCode().isArrowKey()) {
                scene.getRoot().pseudoClassStateChanged(KEYBOARD, true);
            }
        });
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED,
                e -> scene.getRoot().pseudoClassStateChanged(KEYBOARD, false));
    }

    private static void refresh(Scene scene) {
        UiTasks.run(Theme::isSystemDark, dark -> apply(scene, dark), error -> {});
    }

    private static void apply(Scene scene, boolean dark) {
        String wanted = dark ? DARK : LIGHT;
        ObservableList<String> sheets = scene.getStylesheets();
        if (!sheets.contains(wanted)) {
            sheets.setAll(BASE, wanted);
        }
    }

    /** -Dmyeclass.appearance=dark 또는 light를 주면 시스템 설정보다 우선한다(화면 점검용). */
    private static boolean isSystemDark() throws IOException, InterruptedException {
        String override = System.getProperty("myeclass.appearance");
        if (override != null) {
            return override.equalsIgnoreCase("dark");
        }
        if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac")) {
            return false;
        }
        // 라이트 모드에서는 이 키가 없어 오류로 끝난다.
        Process process = new ProcessBuilder("/usr/bin/defaults", "read", "-g", "AppleInterfaceStyle")
                .redirectErrorStream(true)
                .start();
        if (!process.waitFor(2, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return false;
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return process.exitValue() == 0 && output.strip().equalsIgnoreCase("dark");
    }

    private static String css(String name) {
        return Objects.requireNonNull(Theme.class.getResource(name), name).toExternalForm();
    }
}
