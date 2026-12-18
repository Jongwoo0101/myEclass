package com.myeclass.ui;

import com.myeclass.config.LmsUrls;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** 기본 브라우저로 원문을 연다. UI 스레드에서 부르지 않는다. */
public final class BrowserLauncher {

    public void open(URI uri) throws IOException, InterruptedException {
        if (!LmsUrls.canOpen(uri)) {
            throw new IOException("확인되지 않은 주소라서 열지 않았습니다.");
        }
        // macOS에서는 AWT와 JavaFX를 함께 초기화하면 앱이 멈출 수 있어 open 명령을 먼저 쓴다.
        if (System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("mac")) {
            Process process = new ProcessBuilder("/usr/bin/open", uri.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() != 0) {
                throw new IOException("기본 브라우저를 열지 못했습니다.");
            }
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new IOException("이 컴퓨터에서는 브라우저를 자동으로 열 수 없습니다.");
        }
        Desktop.getDesktop().browse(uri);
    }
}
