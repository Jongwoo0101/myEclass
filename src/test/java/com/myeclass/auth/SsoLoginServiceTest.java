package com.myeclass.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.myeclass.Fixtures;
import com.myeclass.crawler.FakeLms;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SsoLoginServiceTest {
    private static FakeLms school() {
        return new FakeLms()
                .page("/sso/login_stand.jsp", Fixtures.html("sso_login"))
                .page("/ilos/main/main_form.acl", Fixtures.html("main"));
    }

    private static LoginResult login(FakeLms lms) throws InterruptedException {
        try (Credentials credentials = new Credentials("test-id", "test-pw".toCharArray())) {
            return new SsoLoginService(lms, Clock.systemUTC()).login(credentials);
        }
    }

    @Test
    void 자동_이동을_따라가_메인이_열리면_성공이다() throws Exception {
        FakeLms lms = school()
                .page("/sso/login_proc.jsp", "<form action='https://eclass.tukorea.ac.kr/ilos/sso/index.jsp' "
                        + "method='post'><input type='hidden' name='token' value='t'></form>"
                        + "<script>document.forms[0].submit();</script>")
                .page("/ilos/sso/index.jsp", "<script>document.location.href="
                        + "\"https://eclass.tukorea.ac.kr/ilos/main/main_form.acl\";</script>");
        assertInstanceOf(LoginResult.Success.class, login(lms));
        assertEquals(List.of("GET /sso/login_stand.jsp", "POST /sso/login_proc.jsp", "POST /ilos/sso/index.jsp",
                "GET /ilos/main/main_form.acl"), lms.requests);
        assertEquals(Map.of("token", "t"), lms.forms.get(1));
    }

    @Test
    void 학번과_비밀번호는_암호화해서만_보낸다() throws Exception {
        FakeLms lms = school().page("/sso/login_proc.jsp", "");
        login(lms);
        String sent = lms.forms.get(0).toString();
        assertFalse(sent.contains("test-id"));
        assertFalse(sent.contains("test-pw"));
        assertEquals("inter", lms.forms.get(0).get("gubun"));
    }

    @Test
    void 거절당하면_학교가_띄운_안내를_전한다() throws Exception {
        FakeLms lms = school().page("/sso/login_proc.jsp",
                "<script>alert('비밀번호가 일치하지 않습니다.');location.href='login_stand.jsp';</script>");
        assertEquals(new LoginResult.Rejected("비밀번호가 일치하지 않습니다."), login(lms));
    }

    @Test
    void 로그인_페이지가_바뀌면_비밀번호를_보내지_않는다() throws Exception {
        FakeLms lms = school().page("/sso/login_stand.jsp", "<html><body>새 로그인</body></html>");
        assertInstanceOf(LoginResult.Unavailable.class, login(lms));
        assertEquals(List.of("GET /sso/login_stand.jsp"), lms.requests);
    }
}
