package com.myeclass.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.application.Platform;

/** 느린 작업은 가상 스레드에서, 화면 갱신은 JavaFX 스레드에서 실행한다. */
public final class UiTasks {
    private UiTasks() {}

    public static <T> Thread run(Callable<T> work, Consumer<T> onSuccess, Consumer<Exception> onError) {
        return Thread.ofVirtual().name("myeclass-task").start(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> onSuccess.accept(result));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                Platform.runLater(() -> onError.accept(e));
            }
        });
    }
}
