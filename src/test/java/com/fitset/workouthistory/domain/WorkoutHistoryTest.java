package com.fitset.workouthistory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutHistoryTest {

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");

    private WorkoutHistory workoutHistory(Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        return WorkoutHistory.create(UUID.randomUUID(), null, startedAt, endedAt, activeDurationSeconds);
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 3600);

            assertThatThrownBy(() -> workoutHistory.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 세션은_시작한_루틴을_참조한다 {

        @Test
        void 루틴_없이_커밋하면_workoutTemplateId가_null() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 3600);

            assertThat(workoutHistory.getWorkoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), workoutTemplateId, STARTED, ENDED, 3600);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(workoutTemplateId);
        }

        @Test
        void 스냅샷을_교체하면_workoutTemplateId도_갱신된다() {
            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), UUID.randomUUID(), STARTED, ENDED, 3600);
            UUID changed = UUID.randomUUID();

            workoutHistory.replaceSnapshot(changed, STARTED, ENDED, 3600);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(changed);
        }
    }

    @Nested
    class 세션_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workoutHistory(ENDED, STARTED, 3600))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void startedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(null, ENDED, 3600))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void endedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(STARTED, null, 3600))
                    .isInstanceOf(NullPointerException.class);
        }

        // 순수 운동 시간은 경과 시간과 별개라, 한 세트도 안 센 세션은 0 이 정상이다.
        @Test
        void activeDurationSeconds가_0이면_통과한다() {
            assertThatCode(() -> workoutHistory(STARTED, ENDED, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        void 스냅샷_교체도_같은_시간_규칙을_적용한다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 3600);

            assertThatThrownBy(() -> workoutHistory.replaceSnapshot(null, ENDED, STARTED, 3600))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

}
