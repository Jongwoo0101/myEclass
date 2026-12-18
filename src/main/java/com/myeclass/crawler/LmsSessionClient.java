package com.myeclass.crawler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;

/**
 * 로그인 세션을 유지하며 학교 페이지를 읽는다.
 * 학교가 자바스크립트 없이는 못 여는 방식으로 바꾸면 헤드리스 브라우저 구현으로 교체한다.
 */
public interface LmsSessionClient {
    /** uri는 리다이렉트를 모두 따라간 뒤의 주소다. */
    record Page(URI uri, String body) {}

    Page get(URI uri) throws IOException, InterruptedException;

    Page post(URI uri, Map<String, String> form) throws IOException, InterruptedException;

    /** 쿠키를 모두 지운다. */
    void clear();
}
