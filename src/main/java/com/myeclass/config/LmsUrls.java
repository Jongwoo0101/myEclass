package com.myeclass.config;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/** 학교 주소 모음. 새 주소는 실제 페이지에서 확인한 것만 추가한다(docs/lms-structure.md). */
public final class LmsUrls {
    /** 사양에 있던 링크 끝의 "&amp;#"는 값이 없는 잔여물이라 제거했다. 이 주소로 폼이 정상 표시된다. */
    public static final URI LOGIN = URI.create(
            "https://ksc.tukorea.ac.kr/sso/login_stand.jsp"
                    + "?returnurl=https%3A%2F%2Feclass.tukorea.ac.kr%2Filos%2Fsso%2Findex.jsp");

    private static final String ECLASS = "https://eclass.tukorea.ac.kr";
    public static final URI MAIN = URI.create(ECLASS + "/ilos/main/main_form.acl");
    public static final URI TODO_LIST = URI.create(ECLASS + "/ilos/mp/todo_list.acl");
    public static final URI ENTER_COURSE = URI.create(ECLASS + "/ilos/st/course/eclass_room2.acl");
    public static final URI REPORT_LIST = URI.create(ECLASS + "/ilos/st/course/report_list.acl");
    public static final URI FILE_LIST = URI.create(ECLASS + "/ilos/co/efile_list.acl");
    public static final String COURSE_HOME = "/ilos/st/course/submain_form.acl";

    public static final URI GROQ_KEYS = URI.create("https://console.groq.com/keys");

    private static final String SCHOOL_DOMAIN = "tukorea.ac.kr";
    private static final Set<URI> OTHER_ALLOWED = Set.of(GROQ_KEYS);

    private LmsUrls() {}

    public static URI report(String reportId) {
        return URI.create(ECLASS + "/ilos/st/course/report_view_form.acl?RT_SEQ=" + encode(reportId));
    }

    /** 과목 입장까지 한 번에 처리하는 원문 주소. */
    public static URI open(String courseKey, String seq, String category) {
        return URI.create(ECLASS + "/ilos/mp/todo_list_connect.acl?SEQ=" + encode(seq)
                + "&gubun=" + encode(category) + "&KJKEY=" + encode(courseKey));
    }

    /** 로그인 정보를 보내거나 쿠키를 주고받아도 되는 곳은 학교 도메인의 https 주소뿐이다. */
    public static boolean isSchool(URI uri) {
        if (uri == null || uri.getHost() == null || !"https".equalsIgnoreCase(uri.getScheme())) {
            return false;
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return host.equals(SCHOOL_DOMAIN) || host.endsWith("." + SCHOOL_DOMAIN);
    }

    /** 크롤링한 링크를 그대로 믿지 않고, 브라우저로 열어도 되는 주소인지 확인한다. */
    public static boolean canOpen(URI uri) {
        return isSchool(uri) || uri != null && OTHER_ALLOWED.contains(uri);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
