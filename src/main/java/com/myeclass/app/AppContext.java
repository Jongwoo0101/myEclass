package com.myeclass.app;

import com.myeclass.ai.AssignmentSummarizer;
import com.myeclass.ai.CachingSummarizer;
import com.myeclass.ai.GroqSummarizer;
import com.myeclass.ai.MockSummarizer;
import com.myeclass.auth.LoginService;
import com.myeclass.auth.MockLoginService;
import com.myeclass.auth.SsoLoginService;
import com.myeclass.config.ApiKey;
import com.myeclass.config.AppPaths;
import com.myeclass.config.MacKeychain;
import com.myeclass.config.SecretStore;
import com.myeclass.config.Settings;
import com.myeclass.crawler.EclassDataSource;
import com.myeclass.crawler.HttpLmsSessionClient;
import com.myeclass.crawler.LmsDataSource;
import com.myeclass.crawler.MockLmsDataSource;
import com.myeclass.storage.Storage;
import com.myeclass.storage.TaskRepository;
import com.myeclass.sync.SyncService;
import com.myeclass.ui.AppState;
import com.myeclass.ui.BrowserLauncher;
import com.myeclass.ui.main.MainView;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Duration;

/** 구현체를 조립하는 유일한 곳. 실제 모드와 예시 모드의 차이는 여기에만 있다. */
public final class AppContext {
    private final Clock clock;
    private final LoginService loginService;
    private final SyncService sync;
    private final TaskRepository tasks;
    private final CachingSummarizer summarizer;
    private final ApiKey apiKey;
    private final Storage storage;

    private AppContext(
            Clock clock, LoginService loginService, LmsDataSource source, AssignmentSummarizer summarizer,
            ApiKey apiKey, Storage storage) {
        this.clock = clock;
        this.loginService = loginService;
        this.apiKey = apiKey;
        this.storage = storage;
        this.sync = new SyncService(source, storage.snapshot());
        this.tasks = new TaskRepository(storage.tasks());
        this.summarizer = new CachingSummarizer(summarizer, storage.summaries());
    }

    public static AppContext real() {
        Clock clock = Clock.systemDefaultZone();
        HttpLmsSessionClient client = new HttpLmsSessionClient();
        Storage storage = Storage.in(AppPaths.dataDir());
        boolean mac = System.getProperty("os.name").startsWith("Mac");
        ApiKey apiKey = new ApiKey(System.getenv("GROQ_API_KEY"),
                mac ? new MacKeychain("myEclass-groq") : SecretStore.inMemory());
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        GroqSummarizer groq = new GroqSummarizer(http, GroqSummarizer.ENDPOINT, apiKey,
                () -> storage.settings().read().orElse(Settings.DEFAULT).groqModel());
        return new AppContext(clock, new SsoLoginService(client, clock), new EclassDataSource(client, clock), groq,
                apiKey, storage);
    }

    /** 임시 폴더를 써서 실제 데이터와 섞이지 않는다. */
    public static AppContext demo() {
        try {
            Clock clock = Clock.systemDefaultZone();
            Storage storage = Storage.in(Files.createTempDirectory("myeclass-demo"));
            return new AppContext(clock, new MockLoginService(), new MockLmsDataSource(clock), new MockSummarizer(),
                    new ApiKey(null, SecretStore.inMemory()), storage);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Clock clock() {
        return clock;
    }

    public LoginService loginService() {
        return loginService;
    }

    public boolean hasSavedData() {
        return sync.current() != null;
    }

    public MainView.Services services(boolean online) {
        return new MainView.Services(new AppState(clock, tasks, sync.current()), sync, summarizer, apiKey,
                new BrowserLauncher(), storage.settings(), online);
    }

    /** 세션과 저장된 학사 정보를 지운다. 직접 등록한 할 일은 남긴다. */
    public void logout() {
        loginService.logout();
        sync.forget();
    }
}
