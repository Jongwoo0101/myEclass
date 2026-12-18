package com.myeclass.ui.today;

import java.time.LocalDate;

/**
 * 학교가 있는 시흥에서 본 그날의 태양. 실제 해 뜨고 지는 시각에 맞춰 하늘색을 정한다.
 * 화면과 떨어진 계산이라 글자 대비까지 단위 테스트로 확인한다.
 */
public final class SkyModel {
    private static final double LATITUDE = Math.toRadians(37.34);
    private static final double LONGITUDE = 126.73;
    private static final double ZONE_LONGITUDE = 135;

    /** 태양 고도(도), 하늘 위쪽 색, 지평선 색, 땅 색. 고도 순서로 적는다. */
    private static final double[][] STOPS = {
        {-90, 0x080C1F, 0x1B2148, 0x05081A},
        {-18, 0x0A1030, 0x27305F, 0x070B20},
        {-9, 0x16205A, 0x6B4A8A, 0x0C1130},
        {-3, 0x23357E, 0xD0667C, 0x141A40},
        {2, 0x2A4A97, 0xF39A66, 0x1A2450},
        {10, 0x1F5CB0, 0xF2C48E, 0x1B3A5E},
        {25, 0x1B62BE, 0x9CCBEE, 0x1C4A5C},
        {90, 0x155CBC, 0x8CC6F2, 0x1B4E58},
    };

    private final double declination;
    private final double equationOfTime;

    public SkyModel(LocalDate date) {
        int day = date.getDayOfYear();
        declination = Math.toRadians(23.44) * Math.sin(2 * Math.PI * (284 + day) / 365.0);
        double b = 2 * Math.PI * (day - 81) / 364.0;
        equationOfTime = 9.87 * Math.sin(2 * b) - 7.53 * Math.cos(b) - 1.5 * Math.sin(b);
    }

    /** 태양 고도(도). 해가 지면 음수다. hour는 시계 시각(0~24). */
    public double altitude(double hour) {
        double solarHour = hour + (4 * (LONGITUDE - ZONE_LONGITUDE) + equationOfTime) / 60;
        double hourAngle = Math.toRadians(15 * (solarHour - 12));
        return Math.toDegrees(Math.asin(Math.sin(LATITUDE) * Math.sin(declination)
                + Math.cos(LATITUDE) * Math.cos(declination) * Math.cos(hourAngle)));
    }

    /** 해가 가장 높이 뜨는 시각. */
    public double noon() {
        return 12 - (4 * (LONGITUDE - ZONE_LONGITUDE) + equationOfTime) / 60;
    }

    public int top(double altitude) {
        return blend(altitude, 1);
    }

    public int horizon(double altitude) {
        return blend(altitude, 2);
    }

    public int ground(double altitude) {
        return blend(altitude, 3);
    }

    /** 글자가 놓이는 위쪽 구간은 짙게 두고 지평선 가까이에서만 밝아진다. fraction은 0(맨 위)~1(지평선). */
    public int sky(double altitude, double fraction) {
        double t = Math.pow(Math.clamp(fraction, 0, 1), 2.6);
        return mix(top(altitude), horizon(altitude), t);
    }

    private static int blend(double altitude, int column) {
        for (int i = 1; i < STOPS.length; i++) {
            if (altitude <= STOPS[i][0]) {
                double t = (altitude - STOPS[i - 1][0]) / (STOPS[i][0] - STOPS[i - 1][0]);
                return mix((int) STOPS[i - 1][column], (int) STOPS[i][column], Math.clamp(t, 0, 1));
            }
        }
        return (int) STOPS[STOPS.length - 1][column];
    }

    private static int mix(int a, int b, double t) {
        int r = (int) Math.round((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t);
        int g = (int) Math.round((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
        int l = (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return r << 16 | g << 8 | l;
    }
}
