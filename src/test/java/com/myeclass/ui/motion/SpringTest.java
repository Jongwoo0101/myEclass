package com.myeclass.ui.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpringTest {
    @Test
    void 기본_스프링은_목표를_넘지_않고_멈춘다() {
        Spring spring = new Spring(0, 1.0, 0.4);
        spring.setTarget(100);
        int frames = 0;
        while (spring.advance(1.0 / 60, 0.1)) {
            assertTrue(spring.value() <= 100.0001);
            assertTrue(++frames < 120);
        }
        assertEquals(100, spring.value());
    }

    @Test
    void 던진_스프링은_살짝_넘쳤다가_돌아온다() {
        Spring spring = new Spring(0, 0.8, 0.4);
        spring.setVelocity(900);
        spring.setTarget(100);
        double highest = 0;
        while (spring.advance(1.0 / 60, 0.1)) {
            highest = Math.max(highest, spring.value());
        }
        assertTrue(highest > 101);
        assertEquals(100, spring.value());
    }

    @Test
    void 움직이는_중에_목표를_바꿔도_위치와_속도가_이어진다() {
        Spring spring = new Spring(0, 1.0, 0.4);
        spring.setTarget(100);
        for (int i = 0; i < 6; i++) {
            spring.advance(1.0 / 60, 0.1);
        }
        double value = spring.value();
        double velocity = spring.velocity();
        spring.setTarget(0);
        assertEquals(value, spring.value());
        assertEquals(velocity, spring.velocity());
        spring.advance(1.0 / 240, 0.1);
        assertTrue(spring.value() > value);
    }

    @Test
    void 놓은_순간의_속도를_재고_멈췄다_놓으면_0이다() {
        VelocityTracker tracker = new VelocityTracker();
        for (int i = 0; i <= 5; i++) {
            tracker.add(i * 16_000_000L, i * 8, 0);
        }
        assertEquals(500, tracker.velocityX(80_000_000L), 1);
        assertEquals(0, tracker.velocityX(400_000_000L));
    }
}
