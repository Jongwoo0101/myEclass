package com.myeclass.auth;

/** 네트워크를 쓰므로 UI 스레드에서 부르지 않는다. */
public interface LoginService {
    LoginResult login(Credentials credentials) throws InterruptedException;

    /** 이 앱이 들고 있는 세션을 버린다. */
    void logout();
}
