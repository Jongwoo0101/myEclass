package com.myeclass.config;

import java.io.IOException;
import java.util.Optional;

/** API 키처럼 파일에 적으면 안 되는 값을 보관한다. */
public interface SecretStore {
    Optional<String> read() throws IOException, InterruptedException;

    void write(String secret) throws IOException, InterruptedException;

    void delete() throws IOException, InterruptedException;

    /** 앱을 끄면 사라지는 저장소. 키체인이 없는 환경과 예시 모드에서 쓴다. */
    static SecretStore inMemory() {
        return new SecretStore() {
            private volatile String value;

            @Override
            public Optional<String> read() {
                return Optional.ofNullable(value);
            }

            @Override
            public void write(String secret) {
                value = secret;
            }

            @Override
            public void delete() {
                value = null;
            }
        };
    }
}
