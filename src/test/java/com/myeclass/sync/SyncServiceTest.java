package com.myeclass.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.myeclass.crawler.LmsDataSource;
import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.crawler.MockLmsDataSource;
import com.myeclass.crawler.SessionExpiredException;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.storage.Storage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SyncServiceTest {
    @TempDir
    Path directory;

    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();

    private SyncService service(LmsDataSource source) {
        SyncService service = new SyncService(source, Storage.in(directory).snapshot());
        service.setListener(new SyncService.Listener() {
            @Override
            public void onProgress(String message) {}

            @Override
            public void onUpdated(LmsSnapshot snapshot) {
                events.add("updated");
            }

            @Override
            public void onSessionExpired() {
                events.add("expired");
            }

            @Override
            public void onFailed(String message) {
                events.add("failed");
            }
        });
        return service;
    }

    private static LmsDataSource failing(Exception error) {
        return new LmsDataSource() {
            @Override
            public LmsSnapshot fetch(LmsSnapshot previous, Consumer<String> progress) throws IOException {
                if (error instanceof IOException io) {
                    throw io;
                }
                throw (RuntimeException) error;
            }

            @Override
            public AssignmentDetail fetchDetail(Assignment assignment) {
                return null;
            }
        };
    }

    private String next() throws InterruptedException {
        return events.poll(5, TimeUnit.SECONDS);
    }

    @Test
    void 동기화한_내용은_다음_실행에서_바로_나온다() throws Exception {
        SyncService first = service(new MockLmsDataSource(Clock.systemDefaultZone()));
        assertNull(first.current());
        first.sync();
        assertEquals("updated", next());
        assertNotNull(service(failing(new IOException())).current());
    }

    @Test
    void 실패_종류를_구분해_알린다() throws Exception {
        service(failing(new SessionExpiredException())).sync();
        assertEquals("expired", next());
        service(failing(new IOException("끊김"))).sync();
        assertEquals("failed", next());
        service(failing(new IllegalStateException("해석 실패"))).sync();
        assertEquals("failed", next());
    }

    @Test
    void 로그아웃하면_저장한_학사_정보를_지운다() throws Exception {
        SyncService service = service(new MockLmsDataSource(Clock.systemDefaultZone()));
        service.sync();
        assertEquals("updated", next());
        service.forget();
        assertNull(service.current());
        assertFalse(Files.exists(directory.resolve("eclass.json")));
    }
}
