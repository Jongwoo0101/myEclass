package com.myeclass.auth;

import java.net.URI;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** 로그인하는 동안 만나는 페이지 하나를 해석한다. 브라우저 대신 자바스크립트 이동을 찾아 준다. */
final class SsoPage {
    private static final Pattern KEY = Pattern.compile("keyHex\\s*=\\s*[\"']([0-9A-Fa-f]{32}|[0-9A-Fa-f]{64})[\"']");
    private static final Pattern LOGIN_ACTION = Pattern.compile("[\"']([^\"']*login_proc\\.jsp[^\"']*)[\"']");
    private static final Pattern ALERT = Pattern.compile("alert\\(\\s*([\"'])(.+?)\\1\\s*\\)");
    private static final Pattern LOCATION = Pattern.compile(
            "location(?:\\.href)?\\s*=\\s*[\"']([^\"']+)[\"']|location\\.(?:replace|assign)\\(\\s*[\"']([^\"']+)[\"']");
    private static final Pattern SUBMIT = Pattern.compile("\\.submit\\(\\s*\\)");

    /** 다음에 보낼 요청. form이 null이면 GET이다. */
    record Hop(URI uri, Map<String, String> form) {}

    private final URI uri;
    private final Document document;
    private final String scripts;

    SsoPage(URI uri, String html) {
        this.uri = uri;
        this.document = Jsoup.parse(html, uri.toString());
        StringBuilder all = new StringBuilder(document.body().attr("onload")).append('\n');
        document.select("script:not([src])").forEach(s -> all.append(s.data()).append('\n'));
        this.scripts = all.toString();
    }

    boolean hasLoginForm() {
        return document.selectFirst("input[name=internalPw]") != null;
    }

    boolean isSignedIn() {
        return document.selectFirst("a[href*=logout.acl]") != null;
    }

    Optional<byte[]> encryptionKey() {
        Matcher m = KEY.matcher(scripts);
        return m.find() ? Optional.of(HexFormat.of().parseHex(m.group(1))) : Optional.empty();
    }

    /** 인증서 로그인용 주소(cert_login_proc.jsp)도 이름이 비슷해서 걸러 낸다. */
    Optional<URI> loginAction() {
        Matcher m = LOGIN_ACTION.matcher(scripts);
        while (m.find()) {
            if (!m.group(1).contains("cert_login_proc")) {
                return resolve(m.group(1));
            }
        }
        return Optional.empty();
    }

    Optional<String> alert() {
        Matcher m = ALERT.matcher(scripts);
        return m.find()
                ? Optional.of(m.group(2).replace("\\n", " ").replace("\\r", "").replace("\\", "").strip())
                : Optional.empty();
    }

    /** 열리자마자 다른 곳으로 보내는 페이지일 때만 다음 요청을 돌려준다. */
    Optional<Hop> nextHop() {
        if (hasLoginForm() || isSignedIn()) {
            return Optional.empty();
        }
        Element form = document.selectFirst("form[action]");
        if (form != null && SUBMIT.matcher(scripts).find()) {
            Map<String, String> fields = new LinkedHashMap<>();
            for (Element input : form.select("input[name]")) {
                fields.put(input.attr("name"), input.attr("value"));
            }
            return resolve(form.attr("action")).map(target -> new Hop(target, fields));
        }
        Matcher m = LOCATION.matcher(scripts);
        if (m.find()) {
            return resolve(m.group(1) != null ? m.group(1) : m.group(2)).map(target -> new Hop(target, null));
        }
        Element refresh = document.selectFirst("meta[http-equiv=refresh]");
        if (refresh != null) {
            String[] parts = refresh.attr("content").split("(?i)url\\s*=", 2);
            if (parts.length == 2) {
                return resolve(parts[1].replaceAll("[\"']", "").strip()).map(target -> new Hop(target, null));
            }
        }
        return Optional.empty();
    }

    private Optional<URI> resolve(String link) {
        try {
            return Optional.of(uri.resolve(link.strip().replace(" ", "%20")));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
