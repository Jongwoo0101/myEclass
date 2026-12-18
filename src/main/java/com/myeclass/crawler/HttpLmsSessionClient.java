package com.myeclass.crawler;

import com.myeclass.config.LmsUrls;
import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** 요청을 하나씩, 간격을 두고 보낸다. 리다이렉트는 학교 주소일 때만 따라간다. */
public final class HttpLmsSessionClient implements LmsSessionClient {
    private static final int MAX_REDIRECTS = 10;
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER);
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(TIMEOUT)
            .cookieHandler(cookies)
            .build();
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Duration gap;
    private final Predicate<URI> allowed;
    private long lastRequest;

    public HttpLmsSessionClient() {
        this(Duration.ofMillis(250), LmsUrls::isSchool);
    }

    HttpLmsSessionClient(Duration gap, Predicate<URI> allowed) {
        this.gap = gap;
        this.allowed = allowed;
        this.lastRequest = System.nanoTime() - gap.toNanos();
    }

    @Override
    public Page get(URI uri) throws IOException, InterruptedException {
        return send(uri, null);
    }

    @Override
    public Page post(URI uri, Map<String, String> form) throws IOException, InterruptedException {
        return send(uri, form.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&")));
    }

    @Override
    public void clear() {
        cookies.getCookieStore().removeAll();
    }

    private Page send(URI target, String form) throws IOException, InterruptedException {
        lock.lockInterruptibly();
        try {
            URI uri = target;
            String body = form;
            for (int i = 0; i <= MAX_REDIRECTS; i++) {
                if (!allowed.test(uri)) {
                    throw new IOException("학교 주소가 아닌 곳으로 이동하려고 해서 멈췄습니다.");
                }
                HttpResponse<String> response = exchange(uri, body);
                int status = response.statusCode();
                if (status >= 300 && status < 400) {
                    String location = response.headers().firstValue("location")
                            .orElseThrow(() -> new IOException("이동할 주소가 없는 응답입니다."));
                    uri = secure(resolve(uri, location));
                    if (status != 307 && status != 308) {
                        body = null;
                    }
                    continue;
                }
                if (status >= 400) {
                    throw new IOException("학교 서버가 오류를 보냈습니다(" + status + ").");
                }
                return new Page(uri, response.body());
            }
            throw new IOException("이동이 너무 많이 반복됩니다.");
        } finally {
            lock.unlock();
        }
    }

    private HttpResponse<String> exchange(URI uri, String form) throws IOException, InterruptedException {
        long wait = gap.toNanos() - (System.nanoTime() - lastRequest);
        if (wait > 0) {
            Thread.sleep(Duration.ofNanos(wait));
        }
        HttpRequest.Builder request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) myEclass/0.2")
                .header("Accept-Language", "ko-KR,ko;q=0.9");
        if (form == null) {
            request.GET();
        } else {
            request.header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(form));
        }
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } finally {
            lastRequest = System.nanoTime();
        }
    }

    private static URI resolve(URI base, String location) throws IOException {
        try {
            return base.resolve(location.strip().replace(" ", "%20"));
        } catch (IllegalArgumentException e) {
            throw new IOException("이동할 주소를 읽지 못했습니다.", e);
        }
    }

    /** 학교 페이지가 http 주소로 보내더라도 암호화된 연결만 쓴다. */
    private static URI secure(URI uri) {
        return "http".equalsIgnoreCase(uri.getScheme()) && uri.getPort() == -1
                ? URI.create("https" + uri.toString().substring(4))
                : uri;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
