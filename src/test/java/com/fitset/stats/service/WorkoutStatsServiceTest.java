package com.fitset.stats.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.stats.dao.WorkoutStatsDao;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.dto.WorkoutStatsResponse;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutStatsServiceTest {

    @Mock
    WorkoutStatsDao workoutStatsDao;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleRepository muscleRepository;

    @Mock
    BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @InjectMocks
    WorkoutStatsService workoutStatsService;

    @Nested
    class 사용자는_기간별_운동_통계를_조회할_수_있다 {

        @Test
        void 조회한_집계와_종목으로_총량과_부위별_분포를_만든다() {
            UUID loginUserId = UUID.randomUUID();
            UUID benchId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            given(workoutStatsDao.findTotalOwnedBy(any(), any())).willReturn(new WorkoutTotal(2, 2, 5400));
            given(workoutStatsDao.findExerciseVolumesOwnedBy(any(), any()))
                    .willReturn(List.of(new ExerciseVolume(benchId, 4, 40, new BigDecimal("2400.00"))));
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchId)))
                    .willReturn(List.of(new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY)));
            given(muscleRepository.findAllByIdIn(List.of(chestId)))
                    .willReturn(List.of(MuscleFixture.chestEntity(chestId)));

            WorkoutStatsResponse stats = workoutStatsService.getWorkoutStats(
                    loginUserId, LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-09"));

            assertThat(stats.workoutCount()).isEqualTo(2);
            assertThat(stats.totalSetCount()).isEqualTo(4);
            assertThat(stats.totalVolume()).isEqualByComparingTo("2400.00");
            assertThat(stats.muscleDistribution())
                    .extracting(WorkoutStatsResponse.InnerMuscleVolumeResponse::name).containsExactly("가슴");
        }

        @Test
        void 기록이_없으면_총량은_0_이고_분포는_비어_있다() {
            given(workoutStatsDao.findTotalOwnedBy(any(), any())).willReturn(new WorkoutTotal(0, 0, 0));
            given(workoutStatsDao.findExerciseVolumesOwnedBy(any(), any())).willReturn(List.of());
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of())).willReturn(List.of());
            given(muscleRepository.findAllByIdIn(List.of())).willReturn(List.of());

            WorkoutStatsResponse stats = workoutStatsService.getWorkoutStats(
                    UUID.randomUUID(), LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-09"));

            assertThat(stats.workoutCount()).isZero();
            assertThat(stats.muscleDistribution()).isEmpty();
        }

        @Test
        void 기간이_잘못되면_조회하지_않고_INVALID_REQUEST_예외() {
            assertThatThrownBy(() ->
                    workoutStatsService.getWorkoutStats(UUID.randomUUID(), LocalDate.parse("2026-07-09"), LocalDate.parse("2026-07-03")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);

            verifyNoInteractions(workoutStatsDao, exerciseMuscleRepository, muscleRepository);
        }
    }
}
