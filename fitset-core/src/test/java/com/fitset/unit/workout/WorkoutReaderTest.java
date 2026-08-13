package com.fitset.unit.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.Workout;
import com.fitset.workout.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.WorkoutCommitRequest.InnerSetRequest;
import com.fitset.workout.WorkoutReader;
import com.fitset.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutReaderTest {

    @Mock
    WorkoutRepository workoutRepository;

    @InjectMocks
    WorkoutReader workoutReader;

    private static Workout 세션() {
        return Workout.create(
                UUID.randomUUID(),
                null,
                Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"),
                3600,
                List.of(new InnerExerciseRequest(UUID.randomUUID(),
                        List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90)))));
    }

    @Nested
    class 세션을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            Workout workout = 세션();
            given(workoutRepository.findById(any())).willReturn(Optional.of(workout));

            // when & then
            assertThat(workoutReader.read(UUID.randomUUID())).isSameAs(workout);
        }

        @Test
        void 존재하지_않으면_WORKOUT_NOT_FOUND_예외() {
            // given
            given(workoutRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> workoutReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
        }
    }
}
