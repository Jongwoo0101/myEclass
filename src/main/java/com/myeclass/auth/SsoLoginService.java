package com.myeclass.auth;

import com.myeclass.config.LmsUrls;
import com.myeclass.crawler.LmsSessionClient;
import com.myeclass.crawler.LmsSessionClient.Page;
import java.io.IOException;
import java.net.URI;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** 학교 통합 로그인. 쿠키는 {@link LmsSessionClient} 안에만 있고 파일로 저장하지 않는다. */
public final class SsoLoginService implements LoginService {
    private static final int MAX_HOPS = 8;

    private final LmsSessionClient client;
    private final Clock clock;

    public SsoLoginService(LmsSessionClient client, Clock clock) {
        this.client = client;
        this.clock = clock;
    }

    @Override
    public LoginResult login(Credentials credentials) throws InterruptedException {
        client.clear();
        try {
            Page first = client.get(LmsUrls.LOGIN);
            SsoPage form = new SsoPage(first.uri(), first.body());
            Optional<byte[]> key = form.encryptionKey();
            Optional<URI> action = form.loginAction();
            if (key.isEmpty() || action.isEmpty()) {
                return new LoginResult.Unavailable("학교 로그인 페이지의 구조가 바뀌어 로그인할 수 없습니다.");
            }
            return follow(client.post(action.get(), encryptedForm(credentials, key.get())));
        } catch (IOException e) {
            return new LoginResult.Unavailable("학교 서버에 연결하지 못했습니다. 인터넷 연결을 확인하고 다시 시도하세요.");
        } catch (GeneralSecurityException e) {
            return new LoginResult.Unavailable("로그인 정보를 암호화하지 못했습니다.");
        }
    }

    @Override
    public void logout() {
        client.clear();
    }

    /** 페이지의 폼과 같은 이름으로 보낸다. 쓰지 않는 기업회원 칸도 브라우저처럼 빈 값으로 함께 보낸다. */
    private Map<String, String> encryptedForm(Credentials credentials, byte[] key) throws GeneralSecurityException {
        long timestamp = clock.millis();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("internalId", SsoCrypto.encrypt(credentials.studentId().toCharArray(), timestamp, key));
        form.put("internalPw", SsoCrypto.encrypt(credentials.password(), timestamp, key));
        form.put("externalId", "");
        form.put("externalPw", "");
        form.put("gubun", "inter");
        return form;
    }

    /** 로그인 뒤 이어지는 자동 이동을 따라가고, 마지막에 eClass 메인이 열리는지로 성공을 판단한다. */
    private LoginResult follow(Page page) throws IOException, InterruptedException {
        String message = "";
        for (int i = 0; i < MAX_HOPS; i++) {
            SsoPage current = new SsoPage(page.uri(), page.body());
            if (current.isSignedIn()) {
                return new LoginResult.Success();
            }
            if (current.hasLoginForm()) {
                // 로그인 페이지의 스크립트에는 원래 alert가 있으므로 여기서는 메시지를 읽지 않는다.
                return new LoginResult.Rejected(message);
            }
            message = current.alert().orElse(message);
            Optional<SsoPage.Hop> hop = current.nextHop();
            if (hop.isEmpty()) {
                break;
            }
            page = hop.get().form() == null
                    ? client.get(hop.get().uri())
                    : client.post(hop.get().uri(), hop.get().form());
        }
        Page main = client.get(LmsUrls.MAIN);
        if (new SsoPage(main.uri(), main.body()).isSignedIn()) {
            return new LoginResult.Success();
        }
        return new LoginResult.Rejected(message);
    }
}
