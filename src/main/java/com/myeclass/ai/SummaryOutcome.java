package com.myeclass.ai;

import com.myeclass.model.SummaryResult;

public sealed interface SummaryOutcome {
    record Ready(SummaryResult summary) implements SummaryOutcome {}

    /** API 키가 없거나 거절당했다. reason은 처음 연결하는 상태면 빈 문자열이다. */
    record NeedsKey(String reason) implements SummaryOutcome {}

    record Failed(String reason) implements SummaryOutcome {}
}
