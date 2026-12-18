package com.myeclass.ui;

import javafx.scene.Parent;

/** 사이드바에서 고르는 화면 하나. */
public interface Page {
    Parent view();

    /** 상태가 바뀔 때마다 불린다. */
    void render();

    /** 오른쪽 상세 화면에 열린 항목. 없으면 null. */
    default void setCurrent(String itemId) {}

    /** 화면에 들어왔을 때 한 번 불린다. */
    default void entered() {}
}
