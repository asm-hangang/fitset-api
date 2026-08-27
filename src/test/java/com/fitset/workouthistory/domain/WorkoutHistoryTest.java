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
    private static final int ELAPSED_SECONDS = 3900;
    private static final int ACTIVE_SECONDS = 3600;

    private WorkoutHistory workoutHistory(Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        return WorkoutHistory.create(UUID.randomUUID(), null, startedAt, endedAt, activeDurationSeconds);
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ACTIVE_SECONDS);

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
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workoutHistory.getWorkoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), workoutTemplateId, STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(workoutTemplateId);
        }

        @Test
        void 스냅샷을_교체하면_workoutTemplateId도_갱신된다() {
            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), UUID.randomUUID(), STARTED, ENDED, ACTIVE_SECONDS);
            UUID changed = UUID.randomUUID();

            workoutHistory.replaceSnapshot(changed, STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(changed);
        }
    }

    @Nested
    class 세션_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workoutHistory(ENDED, STARTED, ACTIVE_SECONDS))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void startedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(null, ENDED, ACTIVE_SECONDS))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void endedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(STARTED, null, ACTIVE_SECONDS))
                    .isInstanceOf(NullPointerException.class);
        }

        // 세션 내내 멈춰 있었으면 0 이 정상이다.
        @Test
        void activeDurationSeconds가_0이면_통과한다() {
            assertThatCode(() -> workoutHistory(STARTED, ENDED, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        void activeDurationSeconds가_경과_시간과_같으면_통과한다() {
            assertThatCode(() -> workoutHistory(STARTED, ENDED, ELAPSED_SECONDS))
                    .doesNotThrowAnyException();
        }

        @Test
        void activeDurationSeconds가_경과_시간을_넘으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workoutHistory(STARTED, ENDED, ELAPSED_SECONDS + 1))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 스냅샷_교체도_같은_시간_규칙을_적용한다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ACTIVE_SECONDS);

            assertThatThrownBy(() -> workoutHistory.replaceSnapshot(null, ENDED, STARTED, ACTIVE_SECONDS))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 일시정지_시간은_경과에서_실제_운동_시간을_뺀_값이다 {

        @Test
        void 실제_운동_시간이_짧은_만큼_일시정지한_것으로_본다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ACTIVE_SECONDS);

            assertThat(workoutHistory.pause()).isEqualTo(ELAPSED_SECONDS - ACTIVE_SECONDS);
        }

        @Test
        void 경과_시간_전체를_운동했으면_일시정지_시간이_0이다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ELAPSED_SECONDS);

            assertThat(workoutHistory.pause()).isZero();
        }

        @Test
        void 스냅샷을_교체하면_다시_계산된다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, ACTIVE_SECONDS);

            workoutHistory.replaceSnapshot(null, STARTED, ENDED, 3000);

            assertThat(workoutHistory.pause()).isEqualTo(ELAPSED_SECONDS - 3000);
        }
    }

}
