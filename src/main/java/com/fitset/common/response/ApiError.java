package com.fitset.common.response;

import java.util.List;

/**
 * 오류 응답 본문. {@code code}·{@code message}와 필드별 상세({@code details})를 담는다.
 */
public record ApiError(String code, String message, List<FieldErrorDetail> details) {
}
