package com.myeclass.ui.motion;

import java.util.ArrayDeque;
import java.util.Deque;

/** 끄는 동안의 최근 위치를 기억해 놓는 순간의 속도를 구한다. */
public final class VelocityTracker {
    private static final long WINDOW = 90_000_000L;

    private record Sample(long time, double x, double y) {}

    private final Deque<Sample> samples = new ArrayDeque<>();

    public void reset() {
        samples.clear();
    }

    public void add(double x, double y) {
        add(System.nanoTime(), x, y);
    }

    void add(long time, double x, double y) {
        samples.addLast(new Sample(time, x, y));
        while (samples.size() > 2 && time - samples.peekFirst().time() > WINDOW) {
            samples.removeFirst();
        }
    }

    public double velocityX() {
        return velocityX(System.nanoTime());
    }

    public double velocityY() {
        return velocityY(System.nanoTime());
    }

    double velocityX(long now) {
        return velocity(now, true);
    }

    double velocityY(long now) {
        return velocity(now, false);
    }

    private double velocity(long now, boolean horizontal) {
        if (samples.size() < 2 || now - samples.peekLast().time() > WINDOW) {
            return 0; // 멈췄다가 놓았으면 던진 것이 아니다
        }
        Sample first = samples.peekFirst();
        Sample last = samples.peekLast();
        double seconds = (last.time() - first.time()) / 1e9;
        if (seconds < 0.005) {
            return 0;
        }
        return (horizontal ? last.x() - first.x() : last.y() - first.y()) / seconds;
    }
}
