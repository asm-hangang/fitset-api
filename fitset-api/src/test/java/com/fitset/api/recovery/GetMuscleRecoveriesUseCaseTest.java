package com.fitset.api.recovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.WorkoutExerciseSetRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetMuscleRecoveriesUseCaseTest {

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    WorkoutExerciseSetRepository workoutExerciseSetRepository;

    @InjectMocks
    GetMuscleRecoveriesUseCase getMuscleRecoveriesUseCase;

    private final UUID loginUserId = UUID.randomUUID();
    private final MuscleCategory 가슴 = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
    private final MuscleCategory 삼두 = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());

    @BeforeEach
    void setUp() {
        given(muscleCategoryRepository.findAll()).willReturn(List.of(가슴, 삼두));
    }

    private void 방금_끝낸_운동이_있다(UUID benchId, int setCount) {
        given(workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(any(), any(), any()))
                .willReturn(List.of(new ExerciseLoad(benchId, Instant.now(), setCount)));
        given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchId)))
                .willReturn(new ExerciseMuscles(List.of(new ExerciseMuscle(benchId, 가슴.getId(), MuscleRole.PRIMARY),
                        new ExerciseMuscle(benchId, 삼두.getId(), MuscleRole.SECONDARY))));
    }

    private int 회복도(List<GetMuscleRecoveriesUseCase.Output.MuscleRecovery> recoveries, MuscleCategory muscle) {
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
            given(workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(any(), any(), any())).willReturn(List.of());
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of())).willReturn(new ExerciseMuscles(List.of()));
            given(userProfileRepository.getMyProfile(loginUserId)).willReturn(UserProfileFixture.profile(loginUserId));

            List<GetMuscleRecoveriesUseCase.Output.MuscleRecovery> recoveries = getMuscleRecoveriesUseCase.execute(new GetMuscleRecoveriesUseCase.Input(loginUserId)).items();

            assertThat(recoveries).hasSize(2).allSatisfy(recovery -> {
                assertThat(recovery.recoveryRate()).isEqualTo(100);
                assertThat(recovery.readyAt()).isNull();
            });
        }

        @Test
        void 방금_끝낸_운동은_친_부위의_회복도를_떨어뜨린다() {
            방금_끝낸_운동이_있다(UUID.randomUUID(), 7);
            given(userProfileRepository.getMyProfile(loginUserId)).willReturn(UserProfileFixture.profile(loginUserId));

            List<GetMuscleRecoveriesUseCase.Output.MuscleRecovery> recoveries = getMuscleRecoveriesUseCase.execute(new GetMuscleRecoveriesUseCase.Input(loginUserId)).items();

            assertThat(회복도(recoveries, 가슴)).isEqualTo(50);
            assertThat(회복도(recoveries, 삼두)).isEqualTo(75);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            given(workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(any(), any(), any())).willReturn(List.of());
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of())).willReturn(new ExerciseMuscles(List.of()));
            given(userProfileRepository.getMyProfile(loginUserId))
                    .willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));

            assertThatThrownBy(() -> getMuscleRecoveriesUseCase.execute(new GetMuscleRecoveriesUseCase.Input(loginUserId)).items())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
