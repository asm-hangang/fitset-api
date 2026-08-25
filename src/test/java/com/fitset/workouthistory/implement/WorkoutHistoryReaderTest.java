package com.fitset.workouthistory.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouthistory.WorkoutHistoryReader;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.WorkoutHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutHistoryReaderTest {

    @Mock
    WorkoutHistoryRepository workoutHistoryRepository;

    @InjectMocks
    WorkoutHistoryReader workoutHistoryReader;

    private static WorkoutHistory 세션() {
        WorkoutHistory workoutHistory = WorkoutHistory.create(UUID.randomUUID(), null, Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"), 3600);
        workoutHistory.addExercise(UUID.randomUUID()).addSet(new BigDecimal("60.00"), 10, 45, 90);
        return workoutHistory;
    }

    @Nested
    class 세션을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            WorkoutHistory workoutHistory = 세션();
            given(workoutHistoryRepository.findById(any())).willReturn(Optional.of(workoutHistory));

            // when & then
            assertThat(workoutHistoryReader.read(UUID.randomUUID())).isSameAs(workoutHistory);
        }

        @Test
        void 존재하지_않으면_WORKOUT_NOT_FOUND_예외() {
            // given
            given(workoutHistoryRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> workoutHistoryReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
        }
    }
}
