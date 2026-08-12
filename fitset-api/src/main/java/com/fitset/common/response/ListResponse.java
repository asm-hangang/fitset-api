package com.fitset.common.response;

import java.util.List;

/**
 * 페이지네이션 없는 전건 목록 응답 공통 래퍼. 응답은 {@code data.items}로 직렬화된다.
 * 커서 페이지네이션이 필요한 목록은 별도의 {@code PageResponse}를 사용한다.
 */
public record ListResponse<T>(List<T> items) {

    public static <T> ListResponse<T> of(List<T> items) {
        return new ListResponse<>(items);
    }
}
