package com.myeclass.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class SsoCryptoTest {
    private static final byte[] KEY = HexFormat.of().parseHex("00112233445566778899aabbccddeeff");

    @Test
    void CryptoJS로_만든_값과_같다() throws Exception {
        byte[] iv = HexFormat.of().parseHex("0f0e0d0c0b0a09080706050403020100");
        assertEquals("Dw4NDAsKCQgHBgUEAwIBALzZxdZ3tuK6RqwDmqwR6lW68SsybDkthFtqXfuxlsqi",
                SsoCrypto.encrypt("test-가나".toCharArray(), 1766041200000L, KEY, iv));
    }

    @Test
    void 매번_다른_값이_나오고_되돌리면_원문과_시각이_나온다() throws Exception {
        String first = SsoCrypto.encrypt("pw+/=".toCharArray(), 42, KEY);
        assertNotEquals(first, SsoCrypto.encrypt("pw+/=".toCharArray(), 42, KEY));
        assertFalse(first.matches(".*[+/=].*"));
        byte[] all = Base64.getUrlDecoder().decode(first);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new IvParameterSpec(all, 0, 16));
        assertEquals("pw+/=|42",
                new String(cipher.doFinal(Arrays.copyOfRange(all, 16, all.length)), StandardCharsets.UTF_8));
    }
}
