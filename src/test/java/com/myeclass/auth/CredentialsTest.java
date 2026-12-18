package com.myeclass.auth;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class CredentialsTest {
    @Test
    void 문자열로_바꿔도_값이_드러나지_않는다() {
        String text = new Credentials("test-id", "test-pw".toCharArray()).toString();
        assertFalse(text.contains("test-id"));
        assertFalse(text.contains("test-pw"));
    }

    @Test
    void 닫으면_비밀번호를_지운다() {
        Credentials credentials = new Credentials("test-id", "abc".toCharArray());
        credentials.close();
        assertArrayEquals(new char[3], credentials.password());
    }
}
