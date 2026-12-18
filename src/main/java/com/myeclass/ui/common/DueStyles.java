package com.myeclass.ui.common;

import com.myeclass.model.DueStatus;
import javafx.scene.Node;

/** 마감 긴급도를 스타일 클래스로 바꾼다. 빨강은 오늘과 지난 마감에만 쓴다. */
public final class DueStyles {
    private DueStyles() {}

    public static void apply(Node node, DueStatus.Urgency urgency) {
        node.getStyleClass().removeAll("due-urgent", "due-soon", "due-normal", "due-done");
        node.getStyleClass().add(switch (urgency) {
            case URGENT -> "due-urgent";
            case SOON -> "due-soon";
            case NORMAL -> "due-normal";
            case DONE -> "due-done";
        });
    }
}
