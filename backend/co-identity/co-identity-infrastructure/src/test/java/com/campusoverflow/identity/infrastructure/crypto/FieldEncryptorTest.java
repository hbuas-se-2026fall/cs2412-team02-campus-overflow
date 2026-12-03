package com.campusoverflow.identity.infrastructure.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class FieldEncryptorTest {

    private static final String KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    @Test
    void rejectsKeyThatIsNot32Bytes() {
        String shortKey = Base64.getEncoder().encodeToString("too-short".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new FieldEncryptor(shortKey))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 字节");
    }

    @Test
    void encryptThenDecryptReturnsOriginalText() {
        FieldEncryptor encryptor = new FieldEncryptor(KEY);
        String plain = "2023001217";
        String encrypted = encryptor.encrypt(plain);

        assertThat(encrypted).isNotEqualTo(plain);
        assertThat(encryptor.decrypt(encrypted)).isEqualTo(plain);
    }

    @Test
    void encryptionUsesRandomIv() {
        FieldEncryptor encryptor = new FieldEncryptor(KEY);
        assertThat(encryptor.encrypt("same")).isNotEqualTo(encryptor.encrypt("same"));
    }

    @Test
    void digestIsDeterministicAndCaseInsensitive() {
        FieldEncryptor encryptor = new FieldEncryptor(KEY);
        String first = encryptor.digest("Ming@Campus.edu");
        assertThat(first).hasSize(64);
        assertThat(encryptor.digest("ming@campus.edu")).isEqualTo(first);
        assertThat(encryptor.digest("other@campus.edu")).isNotEqualTo(first);
    }
}
