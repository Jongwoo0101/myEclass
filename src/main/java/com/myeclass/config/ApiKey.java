package com.myeclass.config;

import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;

/** Groq API 키. 환경변수 GROQ_API_KEY가 있으면 먼저 쓰고, 없으면 보안 저장소에서 읽는다. */
public final class ApiKey {
    private static final Pattern FORMAT = Pattern.compile("gsk_[A-Za-z0-9]{20,}");

    private final String fromEnvironment;
    private final SecretStore store;

    public ApiKey(String fromEnvironment, SecretStore store) {
        this.fromEnvironment = fromEnvironment;
        this.store = store;
    }

    public static boolean looksValid(String key) {
        return FORMAT.matcher(key.strip()).matches();
    }

    public Optional<String> load() throws InterruptedException {
        if (fromEnvironment != null && !fromEnvironment.isBlank()) {
            return Optional.of(fromEnvironment.strip());
        }
        try {
            return store.read();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public void save(String key) throws IOException, InterruptedException {
        store.write(key.strip());
    }
}
