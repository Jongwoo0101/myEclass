package com.myeclass.ui;

import com.myeclass.model.LearningItem;
import com.myeclass.model.PersonalTask;
import java.time.LocalDate;

/** 각 화면이 할 수 있는 일. 실제 처리는 MainView가 한다. */
public interface Actions {
    void open(LearningItem item);

    void openInBrowser(LearningItem item);

    void add(PersonalTask task);

    void update(PersonalTask task);

    void complete(PersonalTask task, boolean completed);

    void move(PersonalTask task, LocalDate date);

    void delete(PersonalTask task);

    /** 빠른 등록 창을 연다. date가 null이 아니면 그날로 시작한다. */
    void quickAdd(LocalDate date);

    void showDay(LocalDate date);

    void notify(String message);
}
