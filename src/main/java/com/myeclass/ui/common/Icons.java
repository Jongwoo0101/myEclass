package com.myeclass.ui.common;

import com.myeclass.model.ItemKind;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/** 24칸 격자에 같은 굵기의 선으로 그린 아이콘. 색은 CSS의 .icon-line이 정한다. */
public enum Icons {
    TODAY("M12 3v2 M12 19v2 M3 12h2 M19 12h2 M5.6 5.6l1.4 1.4 M17 17l1.4 1.4 M5.6 18.4l1.4-1.4 M17 7l1.4-1.4 "
            + "M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0"),
    LIST("M9 6h11 M9 12h11 M9 18h11 M4 6h.01 M4 12h.01 M4 18h.01"),
    CALENDAR("M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z M3 10h18 M8 3v4 M16 3v4"),
    DONE("M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0 M8 12.2l2.8 2.8L16 9.6"),
    ASSIGNMENT("M6 3h8l5 5v12a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M14 3v5h5 M9 13h6 M9 17h4"),
    LECTURE("M4 5h16a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z M10.2 9v6l5-3z"),
    PROJECT("M6 8.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0 M3 19c.4-3.2 2.6-5 6-5s5.600 1.800 6 5 M15.500 5.800a2.800 2.800 0 0 1 0 5.400 "
            + "M17.500 14.300c2 .6 3.200 2.200 3.500 4.700"),
    DISCUSSION("M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-7l-4.500 3.500V17H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z M8 9.500h8 M8 12.800h5"),
    TEST("M4 20l1-4.200L15.800 5a2 2 0 0 1 2.800 0l.4.4a2 2 0 0 1 0 2.800L8.200 19z M13.800 7l3.200 3.200"),
    SURVEY("M6 4h12a1 1 0 0 1 1 1v15a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z M8.500 9.500l1.200 1.200l2-2.200 M14 10h2 "
            + "M8.500 15.500l1.200 1.200l2-2.200 M14 16h2"),
    POLL("M5 20v-7 M12 20V5 M19 20v-10"),
    SEARCH("M4 10.500a6.500 6.500 0 1 0 13 0a6.500 6.500 0 1 0-13 0 M15.500 15.500L20 20"),
    PLUS("M12 5v14 M5 12h14"),
    CLOSE("M6.500 6.500l11 11 M17.500 6.500l-11 11"),
    BACK("M14.500 5.500L8 12l6.500 6.500"),
    FORWARD("M9.500 5.500L16 12l-6.500 6.500"),
    REFRESH("M19.500 12a7.500 7.500 0 1 1-2.300-5.400 M19.500 3.500v4h-4"),
    FILE("M7 3h7l4 4v13a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M14 3v4h4"),
    CHECK("M6 12.500l4 4L18 8");

    private final String path;

    Icons(String path) {
        this.path = path;
    }

    /** 화면 읽기 프로그램에는 들리지 않는다. 아이콘만 있는 버튼에는 따로 이름을 붙인다. */
    public Node node(double size) {
        SVGPath line = new SVGPath();
        line.setContent(path);
        line.getStyleClass().add("icon-line");
        Rectangle frame = new Rectangle(24, 24, Color.TRANSPARENT);
        Group drawing = new Group(frame, line);
        drawing.setScaleX(size / 24);
        drawing.setScaleY(size / 24);
        StackPane box = new StackPane(new Group(drawing));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }

    public static Icons of(ItemKind kind) {
        return switch (kind) {
            case ASSIGNMENT -> ASSIGNMENT;
            case LECTURE -> LECTURE;
            case PROJECT -> PROJECT;
            case DISCUSSION -> DISCUSSION;
            case TEST -> TEST;
            case SURVEY -> SURVEY;
            case POLL -> POLL;
            case PERSONAL -> CHECK;
        };
    }
}
