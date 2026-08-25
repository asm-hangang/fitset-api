package com.fitset.common.page;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

// 클라이언트가 열어 볼 필요 없는 값이라 Base64 로 감싼다. 정렬키만으로는 값이 같은 행을 가를 수 없어 id 를 함께 싣는다.
public record Cursor(
        Instant sortedAt,
        UUID id
) {

    private static final String DELIMITER = "|";

    public static Cursor decode(String encoded) {
        try {
            String plain = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            int boundary = plain.indexOf(DELIMITER);
            return new Cursor(Instant.parse(plain.substring(0, boundary)), UUID.fromString(plain.substring(boundary + 1)));
        } catch (RuntimeException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public String encode() {
        String plain = sortedAt + DELIMITER + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }
}
