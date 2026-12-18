package com.myeclass.app;

import com.myeclass.ui.Theme;
import com.myeclass.ui.UiTasks;
import com.myeclass.ui.login.LoginView;
import com.myeclass.ui.main.MainView;
import com.myeclass.ui.motion.Motion;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public final class MyEclassApp extends Application {
    private final AppContext real = AppContext.real();
    private final StackPane root = new StackPane();
    private MainView main;

    @Override
    public void start(Stage stage) {
        UiTasks.run(() -> {
            Motion.readSystemSetting();
            return true;
        }, read -> {}, error -> {});
        Scene scene = new Scene(root, 1200, 780);
        Theme.install(scene, stage);
        showLogin();

        stage.setTitle("myEclass");
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        closeMain();
        real.loginService().logout();
    }

    private void showLogin() {
        closeMain();
        show(new LoginView(real.loginService(), real.clock(),
                () -> showMain(real, true),
                real.hasSavedData() ? () -> showMain(real, false) : null,
                () -> showMain(AppContext.demo(), true)));
    }

    private void showMain(AppContext context, boolean online) {
        closeMain();
        main = new MainView(context.services(online), this::showLogin, () -> {
            closeMain();
            context.logout();
            showLogin();
        });
        show(main);
    }

    private void closeMain() {
        if (main != null) {
            main.dispose();
            main = null;
        }
    }

    private void show(Parent view) {
        root.getChildren().setAll(view);
    }
}
