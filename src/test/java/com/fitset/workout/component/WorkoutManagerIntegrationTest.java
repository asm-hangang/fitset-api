package com.fitset.workout.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 도메인 ↔ 엔티티 왕복은 실제 DB 로만 확인할 수 있다. 저장한 애그리거트가 그대로 돌아오는지 본다. */
class WorkoutManagerIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    WorkoutManager workoutManager;

    @Autowired
    WorkoutFinder workoutFinder;

    // thumbnailKey 가 유일해야 해서 벤치프레스를 한 번 더 심을 수 없다.
    private Exercise 다른_종목(Exercise exercise) {
        Exercise another = Exercise.create("바벨 스쿼트", "thumbnails/barbell-squat.webp", "videos/barbell-squat.mp4",
                Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS, exercise.getEquipmentId(),
                List.of(new Instruction(1, "바를 어깨에 얹고 앉았다 일어선다.")));
        em.persist(another);
        em.flush();
        return another;
    }

    private UUID 저장된_운동_기록(UUID ownerId, Exercise exercise) {
        UUID workoutId = workoutManager.save(WorkoutFixture.benchNewWorkout(ownerId, null, exercise));
        em.flush();
        em.clear();
        return workoutId;
    }

    @Nested
    class 운동_기록을_저장하면_애그리거트_전체가_남는다 {

        @Test
        void 다시_읽으면_종목과_세트에_생성된_id_가_채워져_있다() {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);

            // when
            Workout found = workoutFinder.read(저장된_운동_기록(UUID.randomUUID(), bench));

            // then
            assertThat(found.id()).isNotNull();
            assertThat(found.exercises().getFirst().id()).isNotNull();
            assertThat(found.exercises().getFirst().sets().getFirst().id()).isNotNull();
        }

        @Test
        void 다시_읽으면_종목과_세트가_담은_순서로_돌아온다() {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 저장된_운동_기록(UUID.randomUUID(), bench);

            // when
            Workout found = workoutFinder.read(workoutId);

            // then
            assertThat(found.exercises()).extracting(WorkoutExercise::exerciseId).containsExactly(bench.getId());
            assertThat(found.exercises().getFirst().sets())
                    .extracting(WorkoutExerciseSet::reps).containsExactly(10, 8);
        }

        @Test
        void 없는_운동_기록이면_WORKOUT_NOT_FOUND_예외() {
            assertThatThrownBy(() -> workoutFinder.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
        }
    }

    @Nested
    class 운동_기록을_교체하면_이전_종목이_남지_않는다 {

        @Test
        void 교체본의_종목만_남는다() {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Exercise squat = 다른_종목(bench);
            UUID ownerId = UUID.randomUUID();
            UUID workoutId = 저장된_운동_기록(ownerId, bench);

            // when
            workoutManager.update(workoutId, WorkoutFixture.benchNewWorkout(ownerId, null, squat));
            em.flush();
            em.clear();

            // then
            Workout found = workoutFinder.read(workoutId);
            assertThat(found.exerciseIds()).containsExactly(squat.getId());
            assertThat(세트_개수(workoutId)).isEqualTo(2);
        }
    }

    @Nested
    class 운동_기록을_지우면_종목과_세트도_사라진다 {

        @Test
        void 하위_행이_남지_않는다() {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 저장된_운동_기록(UUID.randomUUID(), bench);

            // when
            workoutManager.delete(workoutFinder.read(workoutId));
            em.flush();
            em.clear();

            // then
            assertThatThrownBy(() -> workoutFinder.read(workoutId))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
            assertThat(세트_개수(workoutId)).isZero();
        }
    }

    private long 세트_개수(UUID workoutId) {
        return em.createQuery("""
                        select count(s) from WorkoutExerciseSetEntity s
                        where s.workoutExerciseId in (
                                  select e.id from WorkoutExerciseEntity e where e.workoutId = :id)
                        """, Long.class)
                .setParameter("id", workoutId)
                .getSingleResult();
    }
}
