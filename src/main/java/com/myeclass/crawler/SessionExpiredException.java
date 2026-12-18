package com.myeclass.crawler;

import java.io.IOException;

/** 로그인이 풀려서 다시 로그인해야 한다. */
public final class SessionExpiredException extends IOException {
    public SessionExpiredException() {
        super("로그인이 풀렸습니다.");
    }
}
