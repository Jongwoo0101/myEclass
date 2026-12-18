package com.myeclass.sync;

import com.myeclass.crawler.LmsDataSource;
import com.myeclass.crawler.LmsSnapshot;
import com.myeclass.crawler.SessionExpiredException;
import com.myeclass.model.Assignment;
import com.myeclass.model.AssignmentDetail;
import com.myeclass.storage.JsonFile;
import com.myeclass.storage.StoredSnapshot;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** 저장된 내용을 먼저 보여 주고, 요청하거나 정한 시간이 되면 eClass를 다시 읽는다. */
public final class SyncService {
    /** 모든 알림은 작업 스레드에서 온다. 화면은 받아서 JavaFX 스레드로 넘겨야 한다. */
    public interface Listener {
        void onProgress(String message);

        void onUpdated(LmsSnapshot snapshot);

        void onSessionExpired();

        void onFailed(String message);
    }

    private final LmsDataSource source;
    private final JsonFile<StoredSnapshot> file;
    private final AtomicBoolean running = new AtomicBoolean();
    private volatile LmsSnapshot current;
    private volatile Listener listener;
    private volatile Thread worker;
    private Thread timer;

    public SyncService(LmsDataSource source, JsonFile<StoredSnapshot> file) {
        this.source = source;
        this.file = file;
        this.current = file.read().map(SyncService::restore).orElse(null);
    }

    /** 저장된 내용이 없으면 null. */
    public LmsSnapshot current() {
        return current;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** 이미 동기화 중이면 아무 일도 하지 않는다. */
    public void sync() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        worker = Thread.ofVirtual().name("myeclass-sync").start(() -> {
            Listener target = listener;
            try {
                LmsSnapshot result = source.fetch(current, message -> notify(target, l -> l.onProgress(message)));
                store(result);
                notify(target, l -> l.onUpdated(result));
            } catch (SessionExpiredException e) {
                notify(target, Listener::onSessionExpired);
            } catch (IOException e) {
                notify(target, l -> l.onFailed("eClass에 연결하지 못했습니다. 저장된 내용을 보여 줍니다."));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                notify(target, l -> l.onFailed("eClass 화면을 해석하지 못했습니다. 학교 페이지가 바뀌었을 수 있습니다."));
            } finally {
                running.set(false);
            }
        });
    }

    /** 0이면 자동 동기화를 끈다. */
    public synchronized void setInterval(int minutes) {
        if (timer != null) {
            timer.interrupt();
            timer = null;
        }
        if (minutes <= 0) {
            return;
        }
        timer = Thread.ofVirtual().name("myeclass-timer").start(() -> {
            try {
                while (true) {
                    Thread.sleep(Duration.ofMinutes(minutes));
                    sync();
                }
            } catch (InterruptedException e) {
                // 간격이 바뀌었거나 로그아웃했다.
            }
        });
    }

    public AssignmentDetail loadDetail(Assignment assignment) throws IOException, InterruptedException {
        AssignmentDetail detail = source.fetchDetail(assignment);
        synchronized (this) {
            if (current != null) {
                store(current.withDetail(assignment.id(), detail));
            }
        }
        return detail;
    }

    public synchronized void stop() {
        setInterval(0);
        listener = null;
        if (worker != null) {
            worker.interrupt();
        }
    }

    /** 로그아웃할 때 이 컴퓨터에 남은 학사 정보를 지운다. */
    public synchronized void forget() {
        stop();
        current = null;
        try {
            file.delete();
        } catch (IOException e) {
            // 지우지 못하면 다음 로그인 때 새 내용으로 덮어쓴다.
        }
    }

    private synchronized void store(LmsSnapshot snapshot) {
        if (Thread.currentThread().isInterrupted()) {
            return; // 로그아웃한 뒤에 도착한 결과는 버린다
        }
        current = snapshot;
        try {
            file.write(StoredSnapshot.of(snapshot));
        } catch (IOException e) {
            // 저장에 실패해도 화면에는 새 내용이 나온다.
        }
    }

    private static LmsSnapshot restore(StoredSnapshot stored) {
        try {
            return stored.toSnapshot();
        } catch (NullPointerException e) {
            return null; // 예전 형식의 파일
        }
    }

    private void notify(Listener target, Consumer<Listener> event) {
        if (target != null && target == listener) {
            event.accept(target);
        }
    }
}
