package com.fitset.core.exercise.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목 리포지토리")
class ExerciseRepositoryTest extends RepositoryTestSupport {

    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Test
    @DisplayName("근육이 없는 종목도 포함해 종목과 근육을 쿼리 한 번으로 읽는다")
    void fetchesExercisesWithMusclesInOneQuery() {
        Exercise squat = exerciseRepository.save(ExerciseFixture.squatEntity(bench.getEquipmentId()));
        Set<UUID> ids = Set.of(bench.getId(), squat.getId());

        assertQueryCount(1, () -> assertThat(exerciseRepository.findWithMusclesByIdIn(ids))
                .extracting(exercise -> exercise.getMuscles().size())
                .containsExactlyInAnyOrder(2, 0));
    }

    @Nested
    @DisplayName("종목이 모두 있는지 확인할 때")
    class VerifyAllExistByIdIn {

        @Test
        @DisplayName("모두 있으면 전체 개수를 반환한다")
        void passesWhenAllExist() {
            assertThat(exerciseRepository.countByIdIn(Set.of(bench.getId()))).isEqualTo(1);
        }

        @Test
        @DisplayName("없는 종목이 섞이면 존재하는 종목만 반환한다")
        void notFoundWhenAnyMissing() {
            assertThat(exerciseRepository.countByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("엔티티로 받을 때도 없는 종목이 섞이면 존재하는 종목만 반환한다")
        void notFoundWhenAnyMissingByEntities() {
            assertThat(exerciseRepository.findAllByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .hasSize(1);
        }
    }
}
