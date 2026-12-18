package com.myeclass.config;

import java.nio.file.Path;
import java.util.Locale;

/** 앱 데이터를 두는 폴더. -Dmyeclass.data=경로 로 바꿀 수 있다. */
public final class AppPaths {
    private AppPaths() {}

    public static Path dataDir() {
        String override = System.getProperty("myeclass.data");
        if (override != null) {
            return Path.of(override);
        }
        Path home = Path.of(System.getProperty("user.home"));
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        if (os.startsWith("mac")) {
            return home.resolve("Library/Application Support/myEclass");
        }
        String appData = System.getenv("APPDATA");
        if (os.startsWith("windows") && appData != null) {
            return Path.of(appData, "myEclass");
        }
        return home.resolve(".local/share/myEclass");
    }
}
