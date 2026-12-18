package com.myeclass.storage;

import com.myeclass.model.SummaryResult;
import java.util.Set;

/** hash는 요약할 때의 과제 내용. 내용이 바뀌면 저장한 요약을 쓰지 않는다. checked는 끝낸 순서의 번호다. */
public record StoredSummary(String hash, SummaryResult summary, Set<Integer> checked) {}
