package com.myeclass.ui.today;

import java.util.Random;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/** 하늘, 별, 해와 달, 언덕을 그린다. 오늘 화면과 로그인 화면이 함께 쓴다. */
public final class SkyPainter {
    private static final int STARS = 90;
    private static final double SUN_RADIUS = 13;

    private final SkyModel model;
    private final double horizonFraction;
    private final double peakFraction;
    private final double[][] stars = new double[STARS][4];

    /** horizonFraction은 지평선 높이, peakFraction은 해가 가장 높을 때의 높이(위에서부터의 비율). */
    public SkyPainter(SkyModel model, double horizonFraction, double peakFraction) {
        this.model = model;
        this.horizonFraction = horizonFraction;
        this.peakFraction = peakFraction;
        Random random = new Random(20260901);
        for (double[] star : stars) {
            star[0] = random.nextDouble();
            star[1] = random.nextDouble();
            star[2] = 0.5 + random.nextDouble() * 1.1;
            star[3] = 0.35 + random.nextDouble() * 0.65;
        }
    }

    public double x(double hour, double width, double padding) {
        return padding + hour / 24 * (width - 2 * padding);
    }

    /** 해가 지면 같은 자리 반대편에서 달이 뜬다. */
    public double bodyY(double hour, double height) {
        double altitude = model.altitude(hour);
        // 밤에는 가장 깊은 시각을 달의 꼭대기로 삼아, 낮과 밤의 길이 모두 매끈한 호가 되게 한다.
        double peak = Math.abs(model.altitude(altitude >= 0 ? model.noon() : model.noon() + 12));
        double rise = Math.abs(altitude) / Math.max(1, peak);
        return height * (horizonFraction - (horizonFraction - peakFraction) * Math.min(1, rise));
    }

    public void paint(GraphicsContext g, double width, double height, double hour, double padding, boolean path) {
        double altitude = model.altitude(hour);
        double horizon = height * horizonFraction;
        paintSky(g, width, height, horizon, altitude);
        paintStars(g, width, horizon, altitude);
        if (path) {
            paintPath(g, width, height, hour, padding);
        }
        paintBody(g, x(hour, width, padding), bodyY(hour, height), altitude, width);
        paintHills(g, width, height, horizon, altitude);
    }

    private void paintSky(GraphicsContext g, double width, double height, double horizon, double altitude) {
        Stop[] stops = new Stop[9];
        for (int i = 0; i < stops.length; i++) {
            double fraction = i / (double) (stops.length - 1);
            stops[i] = new Stop(fraction, color(model.sky(altitude, fraction), 1));
        }
        g.setFill(new LinearGradient(0, 0, 0, horizon, false, CycleMethod.NO_CYCLE, stops));
        g.fillRect(0, 0, width, height);
    }

    private void paintStars(GraphicsContext g, double width, double horizon, double altitude) {
        double visible = Math.clamp((-altitude - 4) / 12, 0, 1);
        if (visible <= 0) {
            return;
        }
        for (double[] star : stars) {
            double y = star[1] * horizon * 0.92;
            g.setFill(Color.color(1, 1, 1, visible * star[3] * (1 - star[1] * 0.6)));
            double size = star[2] * 1.5;
            g.fillOval(star[0] * width, y, size, size);
        }
    }

    /** 지나온 길은 흐리게, 남은 길은 또렷하게 그린다. */
    private void paintPath(GraphicsContext g, double width, double height, double hour, double padding) {
        for (double h = 0; h <= 24; h += 0.2) {
            boolean passed = h < hour;
            g.setFill(Color.color(1, 1, 1, passed ? 0.22 : 0.62));
            double size = passed ? 1.6 : 2.2;
            g.fillOval(x(h, width, padding) - size / 2, bodyY(h, height) - size / 2, size, size);
        }
    }

    private void paintBody(GraphicsContext g, double x, double y, double altitude, double width) {
        boolean day = altitude >= 0;
        // 낮과 밤이 바뀌는 지평선 근처에서는 흐려졌다가 나타난다.
        double presence = Math.clamp(Math.abs(altitude) / 3, 0, 1);
        double glow = day ? Math.min(170, width * 0.2) : 60;
        Color core = day ? Color.web("#FFF6DC") : Color.web("#E9EDFF");
        Color halo = day ? Color.web(altitude < 12 ? "#FFB46B" : "#FFE9B0") : Color.web("#AFC0FF");
        g.setFill(new RadialGradient(0, 0, x, y, glow, false, CycleMethod.NO_CYCLE,
                new Stop(0, halo.deriveColor(0, 1, 1, (day ? 0.75 : 0.35) * presence)),
                new Stop(0.35, halo.deriveColor(0, 1, 1, (day ? 0.22 : 0.10) * presence)),
                new Stop(1, halo.deriveColor(0, 1, 1, 0))));
        g.fillOval(x - glow, y - glow, glow * 2, glow * 2);
        double radius = day ? SUN_RADIUS : SUN_RADIUS * 0.8;
        g.setFill(core.deriveColor(0, 1, 1, presence));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }

    private void paintHills(GraphicsContext g, double width, double height, double horizon, double altitude) {
        Color ground = color(model.ground(altitude), 1);
        Color far = ground.interpolate(color(model.horizon(altitude), 1), 0.28);
        hill(g, width, height, horizon - 2, 13, 2.1, 0.6, far);
        hill(g, width, height, horizon + 10, 8, 3.4, 2.2, ground);
    }

    private static void hill(
            GraphicsContext g, double width, double height, double base, double swell, double waves, double phase,
            Color color) {
        g.setFill(color);
        g.beginPath();
        g.moveTo(0, height);
        for (double x = 0; x <= width + 8; x += 8) {
            double t = x / width * Math.PI * waves + phase;
            g.lineTo(x, base - swell * (Math.sin(t) * 0.6 + Math.sin(t * 1.9 + 1) * 0.4));
        }
        g.lineTo(width, height);
        g.closePath();
        g.fill();
    }

    private static Color color(int rgb, double opacity) {
        return Color.rgb(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, opacity);
    }
}
