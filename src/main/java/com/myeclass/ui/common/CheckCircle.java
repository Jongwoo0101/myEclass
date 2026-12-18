package com.myeclass.ui.common;

import com.myeclass.ui.motion.SpringValue;
import javafx.scene.AccessibleRole;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

/** 누르면 원이 차오르며 체크 표시가 나타나는 완료 버튼. */
public final class CheckCircle extends Button {
    private final SpringValue fill;
    private boolean checked;

    public CheckCircle(boolean checked, String itemTitle, Runnable onToggle) {
        this.checked = checked;
        getStyleClass().add("check-circle");

        Circle ring = new Circle(10);
        ring.getStyleClass().add("check-ring");
        Circle disc = new Circle(10);
        disc.getStyleClass().add("check-disc");
        SVGPath mark = new SVGPath();
        mark.setContent("M-4.500 0.300 L-1.300 3.500 L4.700 -3");
        mark.getStyleClass().add("check-mark");
        setGraphic(new StackPane(new Group(ring, disc, mark)));

        fill = new SpringValue(checked ? 1 : 0, 0.65, 0.32, 0.002, v -> {
            disc.setScaleX(Math.max(0, v));
            disc.setScaleY(Math.max(0, v));
            mark.setOpacity(Math.clamp(v, 0, 1));
            mark.setScaleX(Math.max(0.4, v));
            mark.setScaleY(Math.max(0.4, v));
        });
        setAccessibleRole(AccessibleRole.CHECK_BOX);
        describe(itemTitle);
        setOnAction(e -> {
            this.checked = !this.checked;
            describe(itemTitle);
            fill.animateTo(this.checked ? 1 : 0);
            onToggle.run();
        });
    }

    public boolean isChecked() {
        return checked;
    }

    private void describe(String itemTitle) {
        setAccessibleText(itemTitle + (checked ? ", 완료함. 누르면 되돌립니다" : ", 누르면 완료합니다"));
    }
}
