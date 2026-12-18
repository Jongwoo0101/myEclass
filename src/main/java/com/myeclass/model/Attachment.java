package com.myeclass.model;

/** 첨부파일 정보. 파일 자체는 내려받지 않는다. sizeBytes를 모르면 -1. */
public record Attachment(String name, long sizeBytes) {

    public String sizeLabel() {
        if (sizeBytes < 0) {
            return "크기 모름";
        }
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        }
        double kb = sizeBytes / 1024.0;
        return kb < 1024 ? "%.0f KB".formatted(kb) : "%.1f MB".formatted(kb / 1024);
    }
}
