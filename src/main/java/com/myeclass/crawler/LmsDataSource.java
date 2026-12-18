package com.myeclass.crawler;

import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import java.io.IOException;
import java.util.function.Consumer;

/** 학사 정보를 가져오는 곳. */
public interface LmsDataSource {
    /**
     * 전체를 다시 읽는다. 일부 과목이 실패하면 previous의 내용을 그대로 두고 {@link LmsSnapshot#issues()}에 알린다.
     * previous는 처음이면 null이다. progress에는 진행 상황을 짧은 문장으로 알린다.
     */
    LmsSnapshot fetch(LmsSnapshot previous, Consumer<String> progress) throws IOException, InterruptedException;

    /** 과제 하나의 상세 내용만 읽는다. */
    AssignmentDetail fetchDetail(Assignment assignment) throws IOException, InterruptedException;
}
