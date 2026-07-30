package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.dto.ExerciseListResponse;
import com.fitset.exercise.dto.ExerciseListResponse.InnerExerciseResponse;
import com.fitset.exercise.dto.ExerciseListResponse.InnerMuscleResponse;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseQueryServiceTest {

    @Mock
    ExerciseRepository exerciseRepository;

    @InjectMocks
    ExerciseQueryService exerciseQueryService;

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 주요_보조_근육이_역할별로_나뉘어_담긴다() {
            Exercise exercise = Exercise.create(
                    "바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE,
                    "https://cdn/bench.webp", "https://cdn/bench.mp4");
            exercise.addMuscle(Muscle.create("가슴", "https://cdn/chest.webp"), MuscleRole.PRIMARY);
            exercise.addMuscle(Muscle.create("삼두", "https://cdn/triceps.webp"), MuscleRole.SECONDARY);
            given(exerciseRepository.findAllWithMuscles()).willReturn(List.of(exercise));

            ExerciseListResponse response = exerciseQueryService.getExercises();

            assertThat(response.exercises()).hasSize(1);
            InnerExerciseResponse summary = response.exercises().get(0);
            assertThat(summary.name()).isEqualTo("바벨 벤치프레스");
            assertThat(summary.difficulty()).isEqualTo(Difficulty.INTERMEDIATE);
            assertThat(summary.primaryMuscles()).extracting(InnerMuscleResponse::name).containsExactly("가슴");
            assertThat(summary.secondaryMuscles()).extracting(InnerMuscleResponse::name).containsExactly("삼두");
        }
    }
}
