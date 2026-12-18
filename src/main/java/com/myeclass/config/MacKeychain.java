package com.myeclass.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** macOS 키체인. 값이 다른 프로세스에 보이지 않도록 명령 인자가 아니라 표준 입력으로 넘긴다. */
public final class MacKeychain implements SecretStore {
    private static final String SECURITY = "/usr/bin/security";
    private static final String ACCOUNT = "myEclass";
    /** 명령 한 줄에 그대로 들어가므로 따옴표나 공백이 있는 값은 받지 않는다. */
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9_\\-.]{8,200}");

    private final String service;

    public MacKeychain(String service) {
        this.service = service;
    }

    @Override
    public Optional<String> read() throws IOException, InterruptedException {
        Result result = run(List.of(SECURITY, "find-generic-password", "-a", ACCOUNT, "-s", service, "-w"), "");
        return result.exitCode() == 0 && !result.output().isBlank()
                ? Optional.of(result.output().strip())
                : Optional.empty();
    }

    @Override
    public void write(String secret) throws IOException, InterruptedException {
        if (!SAFE.matcher(secret).matches()) {
            throw new IOException("키에 쓸 수 없는 글자가 있습니다.");
        }
        run(List.of(SECURITY, "-i"),
                "add-generic-password -U -a " + ACCOUNT + " -s " + service + " -w " + secret + "\n");
        if (!read().map(secret::equals).orElse(false)) {
            throw new IOException("키체인에 저장하지 못했습니다.");
        }
    }

    @Override
    public void delete() throws IOException, InterruptedException {
        run(List.of(SECURITY, "delete-generic-password", "-a", ACCOUNT, "-s", service), "");
    }

    private record Result(int exitCode, String output) {}

    private static Result run(List<String> command, String input) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (var stdin = process.getOutputStream()) {
            stdin.write(input.getBytes(StandardCharsets.UTF_8));
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("키체인이 응답하지 않습니다.");
        }
        return new Result(process.exitValue(), output);
    }
}
