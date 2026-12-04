package com.fitset.core.training.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.dto.MuscleRecoveryListResponse;
import com.fitset.core.training.service.MuscleRecoveryService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("근육 회복 파사드")
class MuscleRecoveryFacadeTest {

    @Mock
    MuscleRecoveryService muscleRecoveryService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    MuscleRecoveryFacade muscleRecoveryFacade;

    private final UUID loginUserId = UUID.randomUUID();
    private final MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
    private final MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());

    @BeforeEach
    void setUp() {
        given(exerciseService.getAllMuscles()).willReturn(List.of(chest, triceps));
    }

    private void noWorkout() {
        given(muscleRecoveryService.getExerciseLoads(any(), any(), any())).willReturn(List.of());
        given(exerciseService.getExerciseMusclesByExerciseIds(List.of())).willReturn(new ExerciseMuscles(List.of()));
    }

    private void justFinishedWorkout(UUID benchId, int setCount) {
        given(muscleRecoveryService.getExerciseLoads(any(), any(), any()))
                .willReturn(List.of(new ExerciseLoad(benchId, Instant.now(), setCount)));
        given(exerciseService.getExerciseMusclesByExerciseIds(List.of(benchId)))
                .willReturn(new ExerciseMuscles(List.of(
                        new ExerciseMuscle(benchId, chest.getId(), MuscleRole.PRIMARY),
                        new ExerciseMuscle(benchId, triceps.getId(), MuscleRole.SECONDARY))));
    }

    private void profileExists() {
        given(profileService.getMyProfile(loginUserId)).willReturn(UserProfileFixture.profile(loginUserId));
    }

    private int recoveryRateOf(
            List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries, MuscleCategory muscle) {
        return recoveries.stream()
                .filter(recovery -> recovery.muscleId().equals(muscle.getId()))
                .findFirst()
                .orElseThrow()
                .recoveryRate();
    }

    @Nested
    @DisplayName("부위별 회복도를 조회할 때")
    class GetMuscleRecoveries {

        @Test
        @DisplayName("기록이 없으면 전 부위가 100 이다")
        void allHundredWhenNoWorkout() {
            noWorkout();
            profileExists();

            List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries =
                    muscleRecoveryFacade.getMuscleRecoveries(loginUserId).items();

            assertThat(recoveries).hasSize(2).allSatisfy(recovery -> {
                assertThat(recovery.recoveryRate()).isEqualTo(100);
                assertThat(recovery.readyAt()).isNull();
            });
        }

        @Test
        @DisplayName("방금 끝낸 운동은 친 부위의 회복도를 떨어뜨린다")
        void lowersRecoveryOfTrainedMuscles() {
            justFinishedWorkout(UUID.randomUUID(), 7);
            profileExists();

            List<MuscleRecoveryListResponse.MuscleRecoveryResponse> recoveries =
                    muscleRecoveryFacade.getMuscleRecoveries(loginUserId).items();

            assertThat(recoveryRateOf(recoveries, chest)).isEqualTo(50);
            assertThat(recoveryRateOf(recoveries, triceps)).isEqualTo(75);
        }

        @Test
        @DisplayName("프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생한다")
        void profileNotFoundWhenMissing() {
            noWorkout();
            given(profileService.getMyProfile(loginUserId))
                    .willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));

            assertThatThrownBy(() -> muscleRecoveryFacade.getMuscleRecoveries(loginUserId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
