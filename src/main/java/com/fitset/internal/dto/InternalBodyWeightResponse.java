package com.fitset.internal.dto;

import com.fitset.user.domain.BodyWeightLog;
import java.math.BigDecimal;
import java.time.Instant;

/** 체중 측정 이력 1건. 같은 날 여러 번 잰 기록도 합치지 않고 원본 그대로 내보낸다(일 단위 정리는 AI 서버 몫). */
public record InternalBodyWeightResponse(Instant measuredAt, BigDecimal weightKg) {

    public static InternalBodyWeightResponse from(BodyWeightLog log) {
        return new InternalBodyWeightResponse(log.getMeasuredAt(), log.getWeightKg());
    }
}
