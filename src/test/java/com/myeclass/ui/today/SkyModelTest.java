package com.myeclass.ui.today;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.myeclass.ui.Contrast;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SkyModelTest {
    /** 태양 중심이 지평선을 지나는 시각. 달력의 일출·일몰은 굴절 때문에 이보다 몇 분 이르고 늦다. */
    private static double crossing(SkyModel sky, double from, double to) {
        boolean rising = sky.altitude(from) < sky.altitude(to);
        for (int i = 0; i < 40; i++) {
            double middle = (from + to) / 2;
            if (sky.altitude(middle) < 0 == rising) {
                from = middle;
            } else {
                to = middle;
            }
        }
        return from;
    }

    @Test
    void 해_뜨고_지는_시각이_실제와_비슷하다() {
        SkyModel winter = new SkyModel(LocalDate.of(2026, 12, 21));
        assertEquals(7.8, crossing(winter, 3, 12), 0.2);
        assertEquals(17.2, crossing(winter, 13, 22), 0.2);
        SkyModel summer = new SkyModel(LocalDate.of(2026, 6, 21));
        assertEquals(5.3, crossing(summer, 2, 12), 0.2);
        assertEquals(19.9, crossing(summer, 13, 23), 0.2);
    }

    /** 글자는 지평선까지 높이의 절반 안쪽에 놓인다. */
    @Test
    void 하루_중_언제라도_하늘_위의_흰_글자가_읽힌다() {
        for (int month = 1; month <= 12; month++) {
            SkyModel sky = new SkyModel(LocalDate.of(2026, month, 15));
            for (double hour = 0; hour < 24; hour += 0.1) {
                double altitude = sky.altitude(hour);
                for (double fraction = 0; fraction <= 0.5; fraction += 0.05) {
                    double ratio = Contrast.ratio(0xFFFFFF, sky.sky(altitude, fraction));
                    assertTrue(ratio >= 4.5, "%d월 %.1f시 높이 %.2f = %.2f:1".formatted(month, hour, fraction, ratio));
                }
            }
        }
    }
}
