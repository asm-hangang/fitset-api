package com.fitset.workouthistory.domain;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

// 운동의 하루·한 달은 사용자가 사는 시간대로 끊는다. 국내 전용 서비스라 KST 로 고정하고, 그 시간대를 아는 곳을 여기 하나로 둔다.
public record WorkoutMonth(YearMonth yearMonth) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public static WorkoutMonth of(String yearMonth) {
        if (yearMonth == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        try {
            return new WorkoutMonth(YearMonth.parse(yearMonth));
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public static LocalDate dateAt(Instant instant) {
        return LocalDate.ofInstant(instant, ZONE);
    }

    public Instant startInclusive() {
        return yearMonth.atDay(1).atStartOfDay(ZONE).toInstant();
    }

    public Instant endExclusive() {
        return yearMonth.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
    }
}
