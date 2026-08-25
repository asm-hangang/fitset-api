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

    private WorkoutHistory workoutHistory(Instant startedAt, Instant endedAt, int pauseSeconds) {
        return WorkoutHistory.create(UUID.randomUUID(), null, startedAt, endedAt, pauseSeconds);
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 300);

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
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 300);

            assertThat(workoutHistory.getWorkoutTemplateId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_workoutTemplateId가_보존된다() {
            UUID workoutTemplateId = UUID.randomUUID();

            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), workoutTemplateId, STARTED, ENDED, 300);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(workoutTemplateId);
        }

        @Test
        void 스냅샷을_교체하면_workoutTemplateId도_갱신된다() {
            WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), UUID.randomUUID(), STARTED, ENDED, 300);
            UUID changed = UUID.randomUUID();

            workoutHistory.replaceSnapshot(changed, STARTED, ENDED, 300);

            assertThat(workoutHistory.getWorkoutTemplateId()).isEqualTo(changed);
        }
    }

    @Nested
    class 세션_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workoutHistory(ENDED, STARTED, 300))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void startedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(null, ENDED, 300))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void endedAt이_없으면_생성할_수_없다() {
            assertThatThrownBy(() -> workoutHistory(STARTED, null, 300))
                    .isInstanceOf(NullPointerException.class);
        }

        // 한 번도 멈추지 않은 세션은 0 이 정상이다.
        @Test
        void pauseSeconds가_0이면_통과한다() {
            assertThatCode(() -> workoutHistory(STARTED, ENDED, 0))
                    .doesNotThrowAnyException();
        }

        @Test
        void pauseSeconds가_경과_시간과_같으면_통과한다() {
            assertThatCode(() -> workoutHistory(STARTED, ENDED, ELAPSED_SECONDS))
                    .doesNotThrowAnyException();
        }

        @Test
        void pauseSeconds가_경과_시간을_넘으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> workoutHistory(STARTED, ENDED, ELAPSED_SECONDS + 1))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 스냅샷_교체도_같은_시간_규칙을_적용한다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 300);

            assertThatThrownBy(() -> workoutHistory.replaceSnapshot(null, ENDED, STARTED, 300))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 실제_운동_시간은_경과에서_일시정지를_뺀_값이다 {

        @Test
        void 일시정지한_만큼_실제_운동_시간이_줄어든다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 300);

            assertThat(workoutHistory.activeDurationSeconds()).isEqualTo(ELAPSED_SECONDS - 300);
        }

        @Test
        void 멈추지_않았으면_경과_시간_전체가_실제_운동_시간이다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 0);

            assertThat(workoutHistory.activeDurationSeconds()).isEqualTo(ELAPSED_SECONDS);
        }

        @Test
        void 스냅샷을_교체하면_다시_계산된다() {
            WorkoutHistory workoutHistory = workoutHistory(STARTED, ENDED, 300);

            workoutHistory.replaceSnapshot(null, STARTED, ENDED, 900);

            assertThat(workoutHistory.activeDurationSeconds()).isEqualTo(ELAPSED_SECONDS - 900);
        }
    }

}
