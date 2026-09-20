package com.fitset.recovery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.MuscleReader;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.recovery.dao.MuscleRecoveryDao;
import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.MuscleRecovery;
import com.fitset.user.component.UserProfileReader;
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
class MuscleRecoveryServiceTest {

    @Mock
    MuscleRecoveryDao muscleRecoveryDao;

    @Mock
    MuscleReader muscleReader;

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    UserProfileReader userProfileReader;

    @InjectMocks
    MuscleRecoveryService muscleRecoveryService;

    private final UUID loginUserId = UUID.randomUUID();
    private final Muscle 가슴 = MuscleFixture.chest(UUID.randomUUID());
    private final Muscle 삼두 = MuscleFixture.triceps(UUID.randomUUID());

    @BeforeEach
    void setUp() {
        given(muscleReader.readAll()).willReturn(List.of(가슴, 삼두));
    }

    private void 방금_끝낸_운동이_있다(UUID benchId, int setCount) {
        given(muscleRecoveryDao.findExerciseLoadsOwnedBy(any(), any()))
                .willReturn(List.of(new ExerciseLoad(benchId, Instant.now(), setCount)));
        given(exerciseReader.readAllByIds(List.of(benchId)))
                .willReturn(List.of(ExerciseFixture.benchPress(benchId, UUID.randomUUID(), List.of(
                        new ExerciseMuscle(UUID.randomUUID(), 가슴.id(), MuscleRole.PRIMARY),
                        new ExerciseMuscle(UUID.randomUUID(), 삼두.id(), MuscleRole.SECONDARY)))));
    }

    private int 회복도(List<MuscleRecovery> recoveries, Muscle muscle) {
        return recoveries.stream()
                .filter(recovery -> recovery.muscleId().equals(muscle.id()))
                .findFirst()
                .orElseThrow()
                .recoveryRate();
    }

    @Nested
    class 사용자는_부위별_회복도를_조회할_수_있다 {

        @Test
        void 기록이_없으면_전_부위가_100_이다() {
            given(muscleRecoveryDao.findExerciseLoadsOwnedBy(any(), any())).willReturn(List.of());
            given(exerciseReader.readAllByIds(List.of())).willReturn(List.of());
            given(userProfileReader.read(loginUserId)).willReturn(UserProfileFixture.profile(loginUserId));

            List<MuscleRecovery> recoveries = muscleRecoveryService.getMuscleRecoveries(loginUserId);

            assertThat(recoveries).hasSize(2).allSatisfy(recovery -> {
                assertThat(recovery.recoveryRate()).isEqualTo(100);
                assertThat(recovery.readyAt()).isNull();
            });
        }

        @Test
        void 방금_끝낸_운동은_친_부위의_회복도를_떨어뜨린다() {
            방금_끝낸_운동이_있다(UUID.randomUUID(), 7);
            given(userProfileReader.read(loginUserId)).willReturn(UserProfileFixture.profile(loginUserId));

            List<MuscleRecovery> recoveries = muscleRecoveryService.getMuscleRecoveries(loginUserId);

            assertThat(회복도(recoveries, 가슴)).isEqualTo(50);
            assertThat(회복도(recoveries, 삼두)).isEqualTo(75);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            given(muscleRecoveryDao.findExerciseLoadsOwnedBy(any(), any())).willReturn(List.of());
            given(exerciseReader.readAllByIds(List.of())).willReturn(List.of());
            given(userProfileReader.read(loginUserId))
                    .willThrow(new BusinessException(ErrorCode.PROFILE_NOT_FOUND));

            assertThatThrownBy(() -> muscleRecoveryService.getMuscleRecoveries(loginUserId))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
