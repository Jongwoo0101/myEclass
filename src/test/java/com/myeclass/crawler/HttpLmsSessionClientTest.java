package com.myeclass.crawler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpLmsSessionClientTest {
    private HttpServer server;
    private String base;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/login", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().add("Set-Cookie", "SID=abc; Path=/; HttpOnly");
            exchange.getResponseHeaders().add("Location", "/home");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/home", exchange -> reply(exchange,
                exchange.getRequestMethod() + " " + exchange.getRequestHeaders().getFirst("Cookie")));
        server.createContext("/echo", exchange -> reply(exchange,
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
        server.createContext("/away", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://localhost:1/evil");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static void reply(com.sun.net.httpserver.HttpExchange exchange, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/html;charset=utf-8");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private static HttpLmsSessionClient client(Duration gap) {
        return new HttpLmsSessionClient(gap, uri -> "127.0.0.1".equals(uri.getHost()));
    }

    @Test
    void 리다이렉트를_따라가며_쿠키를_유지한다() throws Exception {
        HttpLmsSessionClient client = client(Duration.ZERO);
        LmsSessionClient.Page page = client.post(URI.create(base + "/login"), Map.of("id", "가 나"));
        assertEquals("GET SID=abc", page.body());
        assertEquals("/home", page.uri().getPath());
        client.clear();
        assertEquals("GET null", client.get(URI.create(base + "/home")).body());
    }

    @Test
    void 한글과_기호를_폼_형식으로_보낸다() throws Exception {
        assertEquals("q=%EA%B0%80+%26",
                client(Duration.ZERO).post(URI.create(base + "/echo"), Map.of("q", "가 &")).body());
    }

    @Test
    void 허용하지_않은_주소로는_따라가지_않는다() {
        assertThrows(IOException.class, () -> client(Duration.ZERO).get(URI.create(base + "/away")));
    }

    @Test
    void 요청_사이에_간격을_둔다() throws Exception {
        HttpLmsSessionClient client = client(Duration.ofMillis(120));
        long start = System.nanoTime();
        client.get(URI.create(base + "/home"));
        client.get(URI.create(base + "/home"));
        client.get(URI.create(base + "/home"));
        assertTrue(System.nanoTime() - start >= Duration.ofMillis(240).toNanos());
    }
}
