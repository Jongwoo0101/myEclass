package com.myeclass.ui.motion;

import java.util.function.DoubleConsumer;

/** 화면 속성 하나를 움직이는 스프링. JavaFX 스레드에서만 쓴다. */
public final class SpringValue {
    private final Spring spring;
    private final DoubleConsumer output;
    private final double tolerance;
    private Runnable onRest;

    /** tolerance는 멈춘 것으로 볼 차이. 픽셀이면 0.3, 투명도나 배율이면 0.002 정도가 알맞다. */
    public SpringValue(double initial, double damping, double response, double tolerance, DoubleConsumer output) {
        this.spring = new Spring(initial, damping, response);
        this.tolerance = tolerance;
        this.output = output;
        output.accept(initial);
    }

    /** 위치 이동용. 넘치지 않고 멈춘다. */
    public static SpringValue pixels(double initial, DoubleConsumer output) {
        return new SpringValue(initial, 1.0, 0.36, 0.3, output);
    }

    /** 투명도와 배율용. */
    public static SpringValue unit(double initial, DoubleConsumer output) {
        return new SpringValue(initial, 1.0, 0.3, 0.002, output);
    }

    public SpringValue tune(double damping, double response) {
        spring.configure(damping, response);
        return this;
    }

    public void animateTo(double target) {
        animateTo(target, null);
    }

    /** 멈춘 뒤 after를 실행한다. 도중에 목표가 바뀌면 이전 after는 버린다. */
    public void animateTo(double target, Runnable after) {
        spring.setTarget(target);
        onRest = after;
        if (Motion.reduced()) {
            spring.snapTo(target);
            output.accept(target);
            finish();
        } else {
            Motion.start(this);
        }
    }

    /** 끌던 손의 속도(초당)를 이어받는다. */
    public void release(double target, double velocity, Runnable after) {
        spring.setVelocity(velocity);
        animateTo(target, after);
    }

    public void snapTo(double value) {
        Motion.stop(this);
        onRest = null;
        spring.snapTo(value);
        output.accept(value);
    }

    public double value() {
        return spring.value();
    }

    public double target() {
        return spring.target();
    }

    boolean advance(double seconds) {
        boolean moving = spring.advance(seconds, tolerance);
        output.accept(spring.value());
        return moving;
    }

    void finish() {
        Runnable action = onRest;
        onRest = null;
        if (action != null) {
            action.run();
        }
    }
}
