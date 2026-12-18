package com.myeclass.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import org.junit.jupiter.api.Test;

class LmsUrlsTest {
    @Test
    void 학교_https_주소만_믿는다() {
        assertTrue(LmsUrls.isSchool(LmsUrls.MAIN));
        assertTrue(LmsUrls.isSchool(LmsUrls.LOGIN));
        assertFalse(LmsUrls.isSchool(URI.create("http://eclass.tukorea.ac.kr/")));
        assertFalse(LmsUrls.isSchool(URI.create("https://faketukorea.ac.kr/")));
        assertFalse(LmsUrls.isSchool(URI.create("https://tukorea.ac.kr.example.com/")));
        assertFalse(LmsUrls.isSchool(URI.create("file:///Applications")));
        assertFalse(LmsUrls.isSchool(null));
    }

    @Test
    void 브라우저로는_키_발급_페이지도_열_수_있지만_학교_주소는_아니다() {
        assertTrue(LmsUrls.canOpen(LmsUrls.GROQ_KEYS));
        assertFalse(LmsUrls.isSchool(LmsUrls.GROQ_KEYS));
        assertFalse(LmsUrls.canOpen(URI.create("https://console.groq.com/other")));
    }

    @Test
    void 원문_주소의_값은_안전하게_바꿔_넣는다() {
        assertEquals("SEQ=1%262&gubun=report&KJKEY=A1", LmsUrls.open("A1", "1&2", "report").getRawQuery());
    }
}
