package com.fitset.integration.exercise;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.service.ExerciseQueryService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

// N+1 은 연관을 추가하거나 fetch 전략을 바꾸면 조용히 되살아난다. 쿼리 횟수를 고정해 막는다.
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class ExerciseListQueryCountTest {

    private static final int EXERCISE_COUNT = 20;

    @Autowired
    EntityManager em;

    @Autowired
    EntityManagerFactory emf;

    @Autowired
    ExerciseQueryService exerciseQueryService;

    @Nested
    class 종목_목록_조회는_종목_수에_비례해_쿼리가_늘지_않는다 {

        @Test
        void 종목이_여러_개여도_쿼리는_한_번이다() {
            // given
            persistExercises();
            Statistics statistics = emf.unwrap(SessionFactory.class).getStatistics();
            statistics.clear();

            // when
            List<?> exercises = exerciseQueryService.getExercises();

            // then
            assertThat(exercises).hasSize(EXERCISE_COUNT);
            assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
        }
    }

    private void persistExercises() {
        Equipment barbell = Equipment.create("barbell", "바벨");
        Muscle chest = Muscle.create("chest", "가슴");
        Muscle triceps = Muscle.create("triceps", "삼두");
        em.persist(barbell);
        em.persist(chest);
        em.persist(triceps);

        for (int i = 0; i < EXERCISE_COUNT; i++) {
            Exercise exercise = Exercise.create(
                    "종목 " + i,
                    "exercise-" + i,
                    Difficulty.INTERMEDIATE,
                    ExerciseType.WEIGHT_AND_REPS,
                    barbell,
                    List.of(new Instruction(1, "설명")));
            em.persist(exercise);
            em.persist(ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY));
            em.persist(ExerciseMuscle.create(exercise, triceps, MuscleRole.SECONDARY));
        }
        em.flush();
        em.clear();
    }
}
