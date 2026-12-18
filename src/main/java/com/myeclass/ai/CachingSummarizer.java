package com.myeclass.ai;

import com.myeclass.model.Assignment;
import com.myeclass.storage.JsonFile;
import com.myeclass.storage.StoredSummary;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/** 한 번 만든 요약을 저장해 두고, 과제 내용이 그대로면 API를 다시 부르지 않는다. */
public final class CachingSummarizer implements AssignmentSummarizer {
    private final AssignmentSummarizer delegate;
    private final JsonFile<Map<String, StoredSummary>> file;
    private final Map<String, StoredSummary> summaries;

    public CachingSummarizer(AssignmentSummarizer delegate, JsonFile<Map<String, StoredSummary>> file) {
        this.delegate = delegate;
        this.file = file;
        this.summaries = new HashMap<>(file.read().orElse(Map.of()));
    }

    @Override
    public SummaryOutcome summarize(Assignment assignment) throws InterruptedException {
        Optional<StoredSummary> stored = cached(assignment);
        if (stored.isPresent()) {
            return new SummaryOutcome.Ready(stored.get().summary());
        }
        SummaryOutcome outcome = delegate.summarize(assignment);
        if (outcome instanceof SummaryOutcome.Ready ready) {
            put(assignment.id(), new StoredSummary(hash(assignment), ready.summary(), Set.of()));
        }
        return outcome;
    }

    public synchronized Optional<StoredSummary> cached(Assignment assignment) {
        return Optional.ofNullable(summaries.get(assignment.id())).filter(s -> s.hash().equals(hash(assignment)));
    }

    /** 실행 순서에서 끝낸 항목을 기억한다. */
    public void setChecked(Assignment assignment, int index, boolean checked) {
        cached(assignment).ifPresent(stored -> {
            Set<Integer> done = new TreeSet<>(stored.checked());
            if (checked) {
                done.add(index);
            } else {
                done.remove(index);
            }
            put(assignment.id(), new StoredSummary(stored.hash(), stored.summary(), done));
        });
    }

    private synchronized void put(String id, StoredSummary summary) {
        summaries.put(id, summary);
        try {
            file.write(Map.copyOf(summaries));
        } catch (IOException e) {
            // 저장하지 못해도 이번 실행 동안은 메모리에 남아 있다.
        }
    }

    static String hash(Assignment assignment) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(GroqSummarizer.describe(assignment).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
