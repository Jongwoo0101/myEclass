package com.myeclass.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "내일 오후 3시 자료구조 복습" 같은 한 줄에서 날짜, 시각, 제목을 나눈다.
 * 날짜를 못 찾으면 date가 null이고, 시각만 있으면 오늘(이미 지났으면 내일)로 본다.
 */
public record TaskPhrase(String title, LocalDate date, LocalTime time) {
    private static final String TAIL = "(?:까지|에)?(?=\\s|$)";
    private static final String START = "(?:^|(?<=\\s))";

    private static final Pattern RELATIVE = Pattern.compile(START + "(오늘|내일|모레|글피)" + TAIL);
    private static final Pattern AFTER_DAYS = Pattern.compile(START + "(\\d{1,3})\\s?(일|주)\\s?(?:뒤|후)" + TAIL);
    private static final Pattern FULL_DATE =
            Pattern.compile(START + "(\\d{4})[.\\-/]\\s?(\\d{1,2})[.\\-/]\\s?(\\d{1,2})\\.?" + TAIL);
    private static final Pattern MONTH_DAY = Pattern.compile(START + "(\\d{1,2})\\s?월\\s?(\\d{1,2})\\s?일" + TAIL);
    private static final Pattern SLASH_DATE = Pattern.compile(START + "(\\d{1,2})/(\\d{1,2})" + TAIL);
    private static final Pattern WEEKDAY =
            Pattern.compile(START + "(?:(이번\\s?주|다음\\s?주|다다음\\s?주)\\s?)?([월화수목금토일])요일" + TAIL);
    private static final Pattern WEEKEND = Pattern.compile(START + "(이번\\s?|다음\\s?)?주말" + TAIL);
    private static final Pattern CLOCK = Pattern.compile(
            START + "(?:(오전|오후|아침|낮|저녁|밤|새벽)\\s?)?(\\d{1,2})(?::(\\d{2})|시(?:\\s?(반|\\d{1,2}분))?)" + TAIL);
    private static final Pattern WORD_TIME = Pattern.compile(START + "(정오|자정)" + TAIL);
    private static final String DAYS = "월화수목금토일";

    public static TaskPhrase parse(String input, LocalDateTime now) {
        return parse(input, now, null);
    }

    /** 글에 날짜가 없으면 fallback을 쓴다. 캘린더에서 날짜를 골라 둔 채 등록할 때 쓴다. */
    public static TaskPhrase parse(String input, LocalDateTime now, LocalDate fallback) {
        Cutter text = new Cutter(input.strip());
        LocalDate date = findDate(text, now.toLocalDate());
        LocalTime time = findTime(text);
        if (date == null) {
            date = fallback;
        }
        if (date == null && time != null) {
            date = time.isAfter(now.toLocalTime()) ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        }
        return new TaskPhrase(text.rest(), date, time);
    }

    private static LocalDate findDate(Cutter text, LocalDate today) {
        Matcher m;
        if ((m = text.cut(RELATIVE)) != null) {
            return today.plusDays(List.of("오늘", "내일", "모레", "글피").indexOf(m.group(1)));
        }
        if ((m = text.cut(AFTER_DAYS)) != null) {
            long amount = Long.parseLong(m.group(1));
            return m.group(2).equals("주") ? today.plusWeeks(amount) : today.plusDays(amount);
        }
        if ((m = text.cut(FULL_DATE, g -> valid(number(g, 1), number(g, 2), number(g, 3)))) != null) {
            return LocalDate.of(number(m, 1), number(m, 2), number(m, 3));
        }
        for (Pattern pattern : List.of(MONTH_DAY, SLASH_DATE)) {
            if ((m = text.cut(pattern, g -> valid(today.getYear(), number(g, 1), number(g, 2)))) != null) {
                LocalDate date = LocalDate.of(today.getYear(), number(m, 1), number(m, 2));
                // 12월에 "1월 5일"이라고 쓰면 내년이다. 며칠 전 날짜는 올해로 둔다.
                return date.isBefore(today.minusMonths(3)) ? date.plusYears(1) : date;
            }
        }
        if ((m = text.cut(WEEKDAY)) != null) {
            DayOfWeek day = DayOfWeek.of(DAYS.indexOf(m.group(2)) + 1);
            if (m.group(1) == null) {
                return today.with(TemporalAdjusters.nextOrSame(day));
            }
            String week = m.group(1).replace(" ", "");
            int offset = week.startsWith("다다음") ? 2 : week.startsWith("다음") ? 1 : 0;
            return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset).with(day);
        }
        if ((m = text.cut(WEEKEND)) != null) {
            LocalDate saturday = today.getDayOfWeek() == DayOfWeek.SUNDAY
                    ? today
                    : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            boolean next = m.group(1) != null && m.group(1).startsWith("다음");
            return next ? saturday.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)) : saturday;
        }
        return null;
    }

    private static LocalTime findTime(Cutter text) {
        Matcher word = text.cut(WORD_TIME);
        if (word != null) {
            // 자정은 "그날 밤 12시"라는 뜻으로 쓰므로 하루의 끝으로 둔다.
            return word.group(1).equals("정오") ? LocalTime.NOON : LocalTime.of(23, 59);
        }
        Matcher m = text.cut(CLOCK, g -> number(g, 2) <= 24 && minutes(g) < 60);
        if (m == null) {
            return null;
        }
        int hour = number(m, 2);
        int minute = minutes(m);
        if (hour == 24) {
            return LocalTime.of(23, 59);
        }
        String half = m.group(1);
        if (half == null) {
            // "3시"는 오후로 읽는 편이 자연스럽다. 24시간제나 "09:30"처럼 쓴 시각은 그대로 둔다.
            boolean colon = m.group(3) != null;
            return LocalTime.of(!colon && hour >= 1 && hour <= 7 ? hour + 12 : hour, minute);
        }
        boolean morning = half.equals("오전") || half.equals("아침") || half.equals("새벽");
        if (morning) {
            return LocalTime.of(hour == 12 ? 0 : hour, minute);
        }
        if (half.equals("밤") && hour == 12) {
            return LocalTime.of(23, 59);
        }
        return LocalTime.of(hour < 12 ? hour + 12 : hour, minute);
    }

    private static int minutes(Matcher m) {
        if (m.group(3) != null) {
            return number(m, 3);
        }
        if (m.group(4) == null) {
            return 0;
        }
        return m.group(4).equals("반") ? 30 : Integer.parseInt(m.group(4).replace("분", ""));
    }

    private static int number(Matcher m, int group) {
        return Integer.parseInt(m.group(group));
    }

    private static boolean valid(int year, int month, int day) {
        return month >= 1 && month <= 12 && day >= 1 && day <= LocalDate.of(year, month, 1).lengthOfMonth();
    }

    /** 찾은 부분을 원문에서 잘라 내며, 남은 글자가 제목이 된다. */
    private static final class Cutter {
        private String text;

        Cutter(String text) {
            this.text = text;
        }

        Matcher cut(Pattern pattern) {
            return cut(pattern, m -> true);
        }

        Matcher cut(Pattern pattern, Predicate<Matcher> valid) {
            Matcher m = pattern.matcher(text);
            while (m.find()) {
                if (valid.test(m)) {
                    text = text.substring(0, m.start()) + " " + text.substring(m.end());
                    return m;
                }
            }
            return null;
        }

        String rest() {
            List<String> words = new ArrayList<>();
            for (String word : text.strip().split("\\s+")) {
                if (!word.isEmpty()) {
                    words.add(word);
                }
            }
            return String.join(" ", words);
        }
    }
}
