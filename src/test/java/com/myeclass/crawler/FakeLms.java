package com.myeclass.crawler;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 경로마다 정해 둔 응답을 돌려주는 가짜 학교 서버. */
public final class FakeLms implements LmsSessionClient {
    public final List<String> requests = new ArrayList<>();
    public final List<Map<String, String>> forms = new ArrayList<>();
    private final Map<String, String> pages = new HashMap<>();

    public FakeLms page(String pathOrKey, String body) {
        pages.put(pathOrKey, body);
        return this;
    }

    @Override
    public Page get(URI uri) throws IOException {
        requests.add("GET " + uri.getPath());
        return answer(uri, uri.getPath());
    }

    @Override
    public Page post(URI uri, Map<String, String> form) throws IOException {
        requests.add("POST " + uri.getPath());
        forms.add(form);
        String byCourse = uri.getPath() + "#" + form.get("ky");
        return answer(uri, pages.containsKey(byCourse) ? byCourse : uri.getPath());
    }

    @Override
    public void clear() {}

    private Page answer(URI uri, String key) throws IOException {
        String body = pages.get(key);
        if (body == null) {
            throw new IOException("없는 페이지: " + key);
        }
        return new Page(uri, body);
    }
}
