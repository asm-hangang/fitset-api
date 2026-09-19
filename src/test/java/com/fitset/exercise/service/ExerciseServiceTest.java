package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.SimilarExerciseFinder;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceTest {

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    SimilarExerciseFinder similarExerciseFinder;

    @InjectMocks
    ExerciseService service;

    @Nested
    class 사용자는_유사한_종목을_추천받을_수_있다 {

        @Test
        void 요청한_개수가_상한을_넘으면_20개로_자른다() {
            // given
            given(exerciseReader.read(any())).willReturn(ExerciseFixture.benchPress(UUID.randomUUID()));
            given(exerciseReader.readAll()).willReturn(List.of());

            // when
            service.getSimilarExercises(UUID.randomUUID(), 100);

            // then
            then(similarExerciseFinder).should().find(any(), any(), eq(20));
        }

        @Test
        void 요청한_개수가_1보다_작으면_1개로_올린다() {
            // given
            given(exerciseReader.read(any())).willReturn(ExerciseFixture.benchPress(UUID.randomUUID()));
            given(exerciseReader.readAll()).willReturn(List.of());

            // when
            service.getSimilarExercises(UUID.randomUUID(), 0);

            // then
            then(similarExerciseFinder).should().find(any(), any(), eq(1));
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외이고_후보를_읽지_않는다() {
            // given
            given(exerciseReader.read(any())).willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.getSimilarExercises(UUID.randomUUID(), 5))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
            then(similarExerciseFinder).shouldHaveNoInteractions();
        }
    }

    @Nested
    class 다른_도메인이_종목_실물을_붙인다 {

        @Test
        void 식별자_묶음으로_종목을_돌려준다() {
            // given
            UUID exerciseId = UUID.randomUUID();
            List<Exercise> exercises = ExerciseFixture.exercisesOf(List.of(exerciseId));
            given(exerciseReader.readAllByIds(any())).willReturn(exercises);

            // when & then
            assertThat(service.getExercises(Set.of(exerciseId))).isEqualTo(exercises);
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseReader.readAllByIds(any()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.getExercises(Set.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
