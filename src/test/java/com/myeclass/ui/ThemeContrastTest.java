package com.myeclass.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 글자는 4.5:1, 입력 칸 테두리 같은 조작 요소는 3:1 이상이어야 한다(WCAG 2.2 AA). */
class ThemeContrastTest {
    private static final Pattern TOKEN = Pattern.compile("(-[a-z0-9-]+):\\s*#([0-9A-Fa-f]{6})(?:[0-9A-Fa-f]{2})?;");
    private static final String[] BACKGROUNDS = {"-bg", "-surface", "-sidebar-bg", "-hover", "-current"};
    private static final String[][] TEXT_PAIRS = {
        {"-text", "-banner-bg"}, {"-text", "-thumb"}, {"-on-accent", "-accent"}, {"-urgent", "-urgent-bg"},
        {"-urgent", "-surface"}, {"-urgent", "-hover"}, {"-urgent", "-bg"},
        {"-soon", "-surface"}, {"-soon", "-hover"}, {"-soon", "-current"},
        {"-done", "-surface"}, {"-done", "-hover"}, {"-done", "-current"}, {"-accent", "-surface"},
    };
    private static final String[][] CONTROL_PAIRS = {
        {"-field-line", "-bg"}, {"-field-line", "-surface"}, {"-accent", "-bg"}, {"-accent", "-sidebar-bg"},
        {"-urgent", "-current"},
    };

    @ParameterizedTest
    @ValueSource(strings = {"theme-light.css", "theme-dark.css"})
    void 대비가_기준을_넘는다(String file) throws IOException {
        Map<String, Integer> colors = load(file);
        for (String background : BACKGROUNDS) {
            check(file, colors, 4.5, "-text", background);
            check(file, colors, 4.5, "-text-2", background);
        }
        for (int i = 0; i < 8; i++) {
            check(file, colors, 4.5, "-c" + i, "-c" + i + "-bg");
            check(file, colors, 3.0, "-c" + i, "-surface");
        }
        for (String[] pair : TEXT_PAIRS) {
            check(file, colors, 4.5, pair[0], pair[1]);
        }
        for (String[] pair : CONTROL_PAIRS) {
            check(file, colors, 3.0, pair[0], pair[1]);
        }
    }

    @Test
    void 두_모드가_같은_색_이름을_정의한다() throws IOException {
        assertEquals(load("theme-light.css").keySet(), load("theme-dark.css").keySet());
    }

    private static void check(String file, Map<String, Integer> colors, double minimum, String front, String back) {
        double ratio = Contrast.ratio(colors.get(front), colors.get(back));
        assertTrue(ratio >= minimum, "%s: %s / %s = %.2f:1".formatted(file, front, back, ratio));
    }

    private static Map<String, Integer> load(String file) throws IOException {
        try (InputStream in = Theme.class.getResourceAsStream(file)) {
            Matcher matcher = TOKEN.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Map<String, Integer> colors = new TreeMap<>();
            while (matcher.find()) {
                colors.put(matcher.group(1), Integer.parseInt(matcher.group(2), 16));
            }
            return colors;
        }
    }
}
