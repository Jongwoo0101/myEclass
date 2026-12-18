package com.myeclass.auth;

import java.time.Duration;

/** 예시 모드용. 서버에 접속하지 않는다. */
public final class MockLoginService implements LoginService {
    @Override
    public LoginResult login(Credentials credentials) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(400));
        return new LoginResult.Success();
    }

    @Override
    public void logout() {}
}
