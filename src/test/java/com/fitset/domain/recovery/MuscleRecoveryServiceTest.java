package com.fitset.domain.recovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.api.dto.MuscleRecoveryListResponse;
import com.fitset.domain.exercise.ExerciseMuscle;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.MuscleRole;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.WorkoutExerciseSetRepository;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MuscleRecoveryServiceTest {

    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock WorkoutExerciseSetRepository workoutExerciseSetRepository;
    @InjectMocks MuscleRecoveryService muscleRecoveryService;

    private final UUID loginUserId = UUID.randomUUID();
    private final MuscleCategory 가슴 = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
    private final MuscleCategory 삼두 = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());

    @BeforeEach
    void setUp() {
        given(muscleCategoryRepository.findAll()).willReturn(List.of(가슴, 삼두));
    }

    private void 운동_기록이_없다() {
        given(workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(any(), any(), any())).willReturn(List.of());
        given(exerciseMuscleRepository.findByExerciseIdIn(List.of())).willReturn(new ExerciseMuscles(List.of()));
    }

    private void 방금_끝낸_운동이_있다(UUID benchId, int setCount) {
        given(workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(any(), any(), any()))
                .willReturn(List.of(new ExerciseLoad(benchId, Instant.now(), setCount)));
        given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchId)))
                .willReturn(new ExerciseMuscles(List.of(new ExerciseMuscle(benchId, 가슴.getId(), MuscleRole.PRIMARY),
                        new ExerciseMuscle(benchId, 삼두.getId(), MuscleRole.SECONDARY))));
    }

    private void 프로필이_있다() {
        given(userProfileRepository.findByUserId(loginUserId)).willReturn(Optional.of(UserProfileFixture.profile(loginUserId)));
    }

    private int 회복도(List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries, MuscleCategory muscle) {
        return recoveries.stream()
                .filter(recovery -> recovery.muscleId().equals(muscle.getId()))
                .findFirst()
                .orElseThrow()
                .recoveryRate();
    }

    @Nested
    class 사용자는_부위별_회복도를_조회할_수_있다 {

        @Test
        void 기록이_없으면_전_부위가_100_이다() {
            운동_기록이_없다();
            프로필이_있다();

            List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries =
                    muscleRecoveryService.getMuscleRecoveries(loginUserId).items();

            assertThat(recoveries).hasSize(2).allSatisfy(recovery -> {
                assertThat(recovery.recoveryRate()).isEqualTo(100);
                assertThat(recovery.readyAt()).isNull();
            });
        }

        @Test
        void 방금_끝낸_운동은_친_부위의_회복도를_떨어뜨린다() {
            방금_끝낸_운동이_있다(UUID.randomUUID(), 7);
            프로필이_있다();

            List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries =
                    muscleRecoveryService.getMuscleRecoveries(loginUserId).items();

            assertThat(회복도(recoveries, 가슴)).isEqualTo(50);
            assertThat(회복도(recoveries, 삼두)).isEqualTo(75);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            운동_기록이_없다();
            given(userProfileRepository.findByUserId(loginUserId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> muscleRecoveryService.getMuscleRecoveries(loginUserId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
