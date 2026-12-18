package com.myeclass.auth;

public sealed interface LoginResult {
    record Success() implements LoginResult {}

    /** schoolMessage는 학교 페이지가 띄운 안내문. 없으면 빈 문자열이다. */
    record Rejected(String schoolMessage) implements LoginResult {}

    /** 네트워크 장애나 학교 페이지 변경처럼 사용자가 값을 고쳐도 풀리지 않는 실패. */
    record Unavailable(String reason) implements LoginResult {}
}
