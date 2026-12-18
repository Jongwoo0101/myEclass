package com.myeclass.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TaskPhraseTest {
    /** 금요일 */
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 18, 16, 37);

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
        "내일 오후 3시 자료구조 복습, 자료구조 복습, 2026-12-19, 15:00",
        "자료구조 복습 내일까지, 자료구조 복습, 2026-12-19, -",
        "모레 정오에 점심 약속, 점심 약속, 2026-12-20, 12:00",
        "12월 24일 발표 준비, 발표 준비, 2026-12-24, -",
        "1월 5일 계절학기 시작, 계절학기 시작, 2027-01-05, -",
        "12/21 9시 시험, 시험, 2026-12-21, 09:00",
        "월요일 팀 회의 2시 반, 팀 회의, 2026-12-21, 14:30",
        "금요일 저녁 7시 회식, 회식, 2026-12-18, 19:00",
        "다음 주 수요일 멘토링, 멘토링, 2026-12-23, -",
        "주말 대청소, 대청소, 2026-12-19, -",
        "다음 주말 여행, 여행, 2026-12-26, -",
        "3일 뒤 택배 반납, 택배 반납, 2026-12-21, -",
        "2주 후 병원, 병원, 2027-01-01, -",
        "오늘 자정까지 보고서, 보고서, 2026-12-18, 23:59",
        "내일 09:30 수업, 수업, 2026-12-19, 09:30",
        "오전 12시 10분 배포, 배포, 2026-12-19, 00:10",
        "오후 5시 운동, 운동, 2026-12-18, 17:00",
        "오후 2시 운동, 운동, 2026-12-19, 14:00",
        "책 3권 읽기, 책 3권 읽기, -, -",
        "월요일병 극복하기, 월요일병 극복하기, -, -",
        "13월 40일 이상한 날짜, 13월 40일 이상한 날짜, -, -",
        "3시간 공부하기, 3시간 공부하기, -, -",
    })
    void 날짜와_시각을_제목에서_나눈다(String input, String title, LocalDate date, LocalTime time) {
        assertEquals(new TaskPhrase(title, date, time), TaskPhrase.parse(input, NOW));
    }

    @Test
    void 날짜만_있으면_제목은_비어_있다() {
        assertEquals("", TaskPhrase.parse("내일 3시", NOW).title());
    }
}
