package com.myeclass.auth;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 학교 로그인 페이지의 encryptData()와 같은 형식을 만든다.
 * "값|시각"을 AES-CBC로 암호화하고, IV를 앞에 붙여 URL용 Base64(끝의 = 없음)로 바꾼다.
 */
final class SsoCrypto {
    private static final int IV_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SsoCrypto() {}

    static String encrypt(char[] value, long timestamp, byte[] key) throws GeneralSecurityException {
        byte[] iv = new byte[IV_LENGTH];
        RANDOM.nextBytes(iv);
        return encrypt(value, timestamp, key, iv);
    }

    static String encrypt(char[] value, long timestamp, byte[] key, byte[] iv) throws GeneralSecurityException {
        ByteBuffer encoded = StandardCharsets.UTF_8.encode(CharBuffer.wrap(value));
        byte[] suffix = ("|" + timestamp).getBytes(StandardCharsets.UTF_8);
        byte[] plain = new byte[encoded.remaining() + suffix.length];
        int length = encoded.remaining();
        encoded.get(plain, 0, length);
        System.arraycopy(suffix, 0, plain, length, suffix.length);
        Arrays.fill(encoded.array(), (byte) 0);
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            byte[] encrypted = cipher.doFinal(plain);
            byte[] combined = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(combined);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }
}
