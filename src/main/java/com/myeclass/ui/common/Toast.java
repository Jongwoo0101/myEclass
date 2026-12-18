package com.myeclass.ui.common;

import com.myeclass.ui.motion.SpringValue;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

/** 아래에서 올라왔다가 같은 길로 내려가는 짧은 알림. */
public final class Toast extends HBox {
    private final Label message = Nodes.label("", "toast-text");
    private final Button undo;
    private final PauseTransition timer = new PauseTransition(Duration.seconds(5));
    private final SpringValue position;

    public Toast(Runnable onUndo) {
        getStyleClass().add("toast");
        setAlignment(Pos.CENTER);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        undo = Nodes.button("실행 취소", () -> {
            hide();
            onUndo.run();
        }, "toast-button");
        undo.managedProperty().bind(undo.visibleProperty());
        getChildren().addAll(message, undo);
        position = new SpringValue(0, 0.85, 0.38, 0.002, v -> {
            setTranslateY((1 - v) * 70);
            setOpacity(Math.clamp(v, 0, 1));
            setVisible(v > 0.01);
        });
        timer.setOnFinished(e -> hide());
        setOnMouseEntered(e -> timer.pause());
        setOnMouseExited(e -> timer.play());
    }

    public void show(String text, boolean undoable) {
        message.setText(text);
        undo.setVisible(undoable);
        position.animateTo(1);
        timer.playFromStart();
    }

    private void hide() {
        timer.stop();
        position.animateTo(0);
    }
}
