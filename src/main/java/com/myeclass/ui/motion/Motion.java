package com.myeclass.ui.motion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javafx.animation.AnimationTimer;

/** 화면 갱신에 맞춰 스프링을 움직인다. 움직이는 것이 없으면 타이머도 멈춘다. */
public final class Motion {
    private static final double MAX_FRAME = 1.0 / 20;
    private static final Set<SpringValue> ACTIVE = new HashSet<>();
    private static volatile boolean reduced = Boolean.getBoolean("myeclass.reduceMotion");
    private static long lastFrame;

    private static final AnimationTimer TIMER = new AnimationTimer() {
        @Override
        public void handle(long now) {
            double seconds = lastFrame == 0 ? 1.0 / 60 : Math.min(MAX_FRAME, (now - lastFrame) / 1e9);
            lastFrame = now;
            for (SpringValue value : List.copyOf(ACTIVE)) {
                if (ACTIVE.contains(value) && !value.advance(seconds)) {
                    ACTIVE.remove(value);
                    value.finish();
                }
            }
            if (ACTIVE.isEmpty()) {
                lastFrame = 0;
                stop();
            }
        }
    };

    private Motion() {}

    /** macOS의 '동작 줄이기'를 켰으면 모든 스프링이 곧바로 목표로 간다. */
    public static boolean reduced() {
        return reduced;
    }

    /** 시스템 설정을 읽는다. 명령을 실행하므로 UI 스레드에서 부르지 않는다. */
    public static void readSystemSetting() throws IOException, InterruptedException {
        if (!System.getProperty("os.name").startsWith("Mac") || reduced) {
            return;
        }
        Process process = new ProcessBuilder(
                "/usr/bin/defaults", "read", "com.apple.universalaccess", "reduceMotion")
                .redirectErrorStream(true)
                .start();
        if (process.waitFor(2, TimeUnit.SECONDS)) {
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            reduced = process.exitValue() == 0 && output.strip().equals("1");
        } else {
            process.destroyForcibly();
        }
    }

    static void start(SpringValue value) {
        ACTIVE.add(value);
        TIMER.start();
    }

    static void stop(SpringValue value) {
        ACTIVE.remove(value);
    }

    /** 손을 뗀 속도로 미끄러졌을 때 멈출 거리. 스크롤 감속과 같은 식이다. */
    public static double project(double velocityPerSecond) {
        double rate = 0.99;
        return velocityPerSecond / 1000 * rate / (1 - rate);
    }

    /** 끝을 넘어서 끌수록 점점 덜 따라온다. */
    public static double rubberBand(double overshoot, double dimension) {
        double constant = 0.55;
        return overshoot * dimension * constant / (dimension + constant * Math.abs(overshoot));
    }
}
