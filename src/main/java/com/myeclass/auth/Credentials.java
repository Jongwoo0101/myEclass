package com.myeclass.auth;

import java.util.Arrays;

/**
 * 로그인하는 동안만 메모리에 두는 값. try-with-resources로 감싸면 끝날 때 비밀번호를 지운다.
 * 로그에 찍혀도 값이 드러나지 않도록 toString을 가린다.
 */
public final class Credentials implements AutoCloseable {
    private final String studentId;
    private final char[] password;

    public Credentials(String studentId, char[] password) {
        this.studentId = studentId.strip();
        this.password = password.clone();
    }

    public String studentId() {
        return studentId;
    }

    public char[] password() {
        return password;
    }

    @Override
    public void close() {
        Arrays.fill(password, '\0');
    }

    @Override
    public String toString() {
        return "Credentials[비공개]";
    }
}
