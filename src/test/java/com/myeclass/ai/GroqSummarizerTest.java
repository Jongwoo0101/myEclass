package com.myeclass.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myeclass.config.ApiKey;
import com.myeclass.config.LmsUrls;
import com.myeclass.config.SecretStore;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.model.Course;
import com.myeclass.storage.Storage;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GroqSummarizerTest {
    private static final String KEY = "gsk_" + "a1B2".repeat(10);
    private static final String ANSWER = """
            {"choices":[{"message":{"content":"{\\"requirements\\":[\\"구현\\"],\\"submission\\":\\"PDF\\",\\"cautions\\":[],\\"checklist\\":[\\"시작\\",\\"제출\\"]}"}}]}""";

    @TempDir
    Path directory;

    private final AtomicInteger calls = new AtomicInteger();
    private HttpServer server;
    private volatile int status = 200;
    private volatile String lastBody;
    private volatile String lastAuthorization;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            lastBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
            if (status == 429) {
                exchange.getResponseHeaders().add("retry-after", "12");
            }
            byte[] body = ANSWER.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static Assignment assignment(String body) {
        AssignmentDetail detail = new AssignmentDetail(body, List.of(), List.of(), LocalDateTime.MIN);
        return new Assignment("report:1", new Course("A1", "운영체제", true), "보고서",
                LocalDateTime.of(2026, 12, 18, 18, 0), false, detail, LmsUrls.MAIN);
    }

    private GroqSummarizer groq(String key) {
        URI endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        return new GroqSummarizer(http, endpoint, new ApiKey(key, SecretStore.inMemory()),
                () -> "openai/gpt-oss-120b");
    }

    @Test
    void 응답을_구조화된_요약으로_바꾼다() throws Exception {
        SummaryOutcome.Ready ready =
                assertInstanceOf(SummaryOutcome.Ready.class, groq(KEY).summarize(assignment("본문")));
        assertEquals(List.of("시작", "제출"), ready.summary().checklist());
        assertEquals("Bearer " + KEY, lastAuthorization);
        JsonObject sent = JsonParser.parseString(lastBody).getAsJsonObject();
        assertEquals("openai/gpt-oss-120b", sent.get("model").getAsString());
        assertTrue(sent.toString().contains("본문"));
    }

    @Test
    void 키가_없으면_요청하지_않고_안내한다() throws Exception {
        assertEquals(new SummaryOutcome.NeedsKey(""), groq(null).summarize(assignment("본문")));
        assertEquals(0, calls.get());
    }

    @Test
    void 거절과_사용량_초과를_구분한다() throws Exception {
        status = 401;
        assertInstanceOf(SummaryOutcome.NeedsKey.class, groq(KEY).summarize(assignment("본문")));
        status = 429;
        SummaryOutcome.Failed failed =
                assertInstanceOf(SummaryOutcome.Failed.class, groq(KEY).summarize(assignment("본문")));
        assertTrue(failed.reason().contains("12초"));
    }

    @Test
    void 엉뚱한_응답에도_멈추지_않는다() {
        assertInstanceOf(SummaryOutcome.Failed.class, GroqSummarizer.parse("{}"));
        assertInstanceOf(SummaryOutcome.Failed.class, GroqSummarizer.parse("<html>"));
    }

    @Test
    void 내용이_같으면_다시_요청하지_않고_바뀌면_새로_요약한다() throws Exception {
        CachingSummarizer first = new CachingSummarizer(groq(KEY), Storage.in(directory).summaries());
        first.summarize(assignment("본문"));
        first.setChecked(assignment("본문"), 1, true);

        CachingSummarizer reopened = new CachingSummarizer(groq(KEY), Storage.in(directory).summaries());
        assertInstanceOf(SummaryOutcome.Ready.class, reopened.summarize(assignment("본문")));
        assertEquals(1, calls.get());
        assertEquals(Set.of(1), reopened.cached(assignment("본문")).orElseThrow().checked());

        reopened.summarize(assignment("바뀐 본문"));
        assertEquals(2, calls.get());
    }

    @Test
    void 키_형식을_확인한다() {
        assertTrue(ApiKey.looksValid(" " + KEY + "\n"));
        assertTrue(!ApiKey.looksValid("sk-123"));
    }
}
