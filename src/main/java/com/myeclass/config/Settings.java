package com.myeclass.config;

/** 사용자가 바꾸는 설정. syncMinutes가 0이면 직접 새로고침할 때만 동기화한다. */
public record Settings(int syncMinutes, String groqModel) {
    public static final Settings DEFAULT = new Settings(30, "openai/gpt-oss-120b");

    public Settings withSyncMinutes(int minutes) {
        return new Settings(minutes, groqModel);
    }
}
