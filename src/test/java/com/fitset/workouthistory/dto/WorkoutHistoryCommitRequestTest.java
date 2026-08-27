package com.fitset.workouthistory.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerExerciseRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerSetRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 값 범위·개수 규칙은 도메인이 아니라 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
class WorkoutHistoryCommitRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");

    private static WorkoutHistoryCommitRequest 요청(int activeDurationSeconds, List<InnerExerciseRequest> exercises) {
        return new WorkoutHistoryCommitRequest(null, STARTED, ENDED, activeDurationSeconds, exercises);
    }

    private static InnerExerciseRequest 종목(List<InnerSetRequest> sets) {
        return new InnerExerciseRequest(UUID.randomUUID(), sets);
    }

    private static InnerSetRequest 세트(String weight, Integer reps, Integer durationSeconds, Integer restSeconds) {
        return new InnerSetRequest(
                weight == null ? null : new BigDecimal(weight), reps, durationSeconds, restSeconds);
    }

    private static InnerSetRequest 기본_세트() {
        return 세트("60.00", 10, 45, 90);
    }

    @Nested
    class 세션은_종목을_1개_이상_100개_이하로_가진다 {

        @Test
        void 종목이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of()))).isNotEmpty();
        }

        @Test
        void 종목이_100개를_초과하면_거른다() {
            List<InnerExerciseRequest> tooMany =
                    Stream.generate(() -> 종목(List.of(기본_세트()))).limit(101).toList();

            assertThat(VALIDATOR.validate(요청(3600, tooMany))).isNotEmpty();
        }

        @Test
        void 한_개면_통과한다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of(기본_세트())))))).isEmpty();
        }
    }

    @Nested
    class 종목은_세트를_1개_이상_100개_이하로_가진다 {

        @Test
        void 세트가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of()))))).isNotEmpty();
        }

        @Test
        void 세트가_100개를_초과하면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(Collections.nCopies(101, 기본_세트()))))))
                    .isNotEmpty();
        }
    }

    @Nested
    class 기록값은_음수가_아니면_된다 {

        @Test
        void 실제_운동_시간이_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(-1, List.of(종목(List.of(기본_세트())))))).isNotEmpty();
        }

        @Test
        void 무게가_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of(세트("-1.00", 10, 45, 90)))))))
                    .isNotEmpty();
        }

        @Test
        void 횟수가_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of(세트("60.00", -1, 45, 90)))))))
                    .isNotEmpty();
        }

        @Test
        void 휴식_시간이_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of(세트("60.00", 10, 45, -1)))))))
                    .isNotEmpty();
        }

        @Test
        void 값이_없으면_통과한다() {
            assertThat(VALIDATOR.validate(요청(3600, List.of(종목(List.of(세트(null, null, null, null)))))))
                    .isEmpty();
        }
    }
}
