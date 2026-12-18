package com.myeclass.ui.motion;

/**
 * 감쇠 스프링. damping 1.0은 넘치지 않고 멈추고, 1보다 작으면 살짝 튕긴다.
 * response는 목표에 다가가는 빠르기(초)다. 움직이는 중에 목표를 바꿔도 지금 위치와 속도에서 이어진다.
 */
public final class Spring {
    private static final double STEP = 1.0 / 240;

    private double damping;
    private double omega;
    private double value;
    private double velocity;
    private double target;

    public Spring(double initial, double damping, double response) {
        this.value = initial;
        this.target = initial;
        configure(damping, response);
    }

    public void configure(double newDamping, double response) {
        this.damping = newDamping;
        this.omega = 2 * Math.PI / response;
    }

    public void setTarget(double newTarget) {
        target = newTarget;
    }

    public void setVelocity(double newVelocity) {
        velocity = newVelocity;
    }

    public void snapTo(double newValue) {
        value = newValue;
        target = newValue;
        velocity = 0;
    }

    /** 시간을 흘려보낸다. 거의 멈췄으면 목표에 맞추고 false를 돌려준다. */
    public boolean advance(double seconds, double tolerance) {
        for (double left = seconds; left > 0; left -= STEP) {
            double dt = Math.min(STEP, left);
            double acceleration = -omega * omega * (value - target) - 2 * damping * omega * velocity;
            velocity += acceleration * dt;
            value += velocity * dt;
        }
        if (Math.abs(value - target) < tolerance && Math.abs(velocity) < tolerance * 10) {
            value = target;
            velocity = 0;
            return false;
        }
        return true;
    }

    public double value() {
        return value;
    }

    public double velocity() {
        return velocity;
    }

    public double target() {
        return target;
    }
}
