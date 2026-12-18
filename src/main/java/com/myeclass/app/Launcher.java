package com.myeclass.app;

import javafx.application.Application;

/** Application을 상속하지 않은 시작점. JavaFX가 클래스패스에 있어도 실행된다. */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        Application.launch(MyEclassApp.class, args);
    }
}
