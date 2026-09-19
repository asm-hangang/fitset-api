package com.fitset.workout.component;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PersonalRecordManagerIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    PersonalRecordManager personalRecordManager;

    @Autowired
    PersonalRecordRepository personalRecordRepository;

    @Autowired
    WorkoutManager workoutManager;

    @Autowired
    WorkoutFinder workoutFinder;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private NewWorkoutSet 중량_세트(String weight, int reps) {
        return new NewWorkoutSet(new BigDecimal(weight), reps, 0, 60);
    }

    private UUID 운동을_남긴다(Exercise exercise, Instant startedAt, NewWorkoutSet... sets) {
        UUID workoutId = workoutManager.save(new NewWorkout(ownerId, null, startedAt,
                startedAt.plusSeconds(3600), WorkoutFixture.ACTIVE_DURATION_SECONDS,
                List.of(new NewWorkoutExercise(exercise.id(), List.of(sets)))));
        em.flush();

        return workoutId;
    }

    private UUID 운동을_남긴다(Exercise exercise, NewWorkoutSet... sets) {
        return 운동을_남긴다(exercise, WorkoutFixture.STARTED_AT, sets);
    }

    private List<PersonalRecord> 최고_기록을_다시_센다(Exercise exercise) {
        return personalRecordManager.renew(ownerId, Set.of(exercise.id()));
    }

    private Optional<PersonalRecordEntity> 최고_기록(Exercise exercise) {
        em.flush();
        em.clear();

        return personalRecordRepository.findByUserIdAndExerciseIdIn(ownerId, Set.of(exercise.id()))
                .stream().findFirst();
    }

    private UUID 첫_세트_id(UUID workoutId) {
        return workoutFinder.read(workoutId).exercises().getFirst().sets().getFirst().id();
    }

    @Nested
    class 운동을_기록하면_종목별_최고_기록이_남는다 {

        @Test
        void 처음_해_본_종목이면_최고_기록이_새로_생긴다() {
            // given
            UUID workoutId = 운동을_남긴다(bench, 중량_세트("100.00", 5));

            // when
            List<PersonalRecord> renewed = 최고_기록을_다시_센다(bench);

            // then
            assertThat(renewed).hasSize(1);
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getEstimatedOneRepMax, PersonalRecordEntity::getSetId)
                    .containsExactly(new BigDecimal("116.67"), 첫_세트_id(workoutId));
        }

        @Test
        void 지난_기록을_넘어서면_갈아치우고_돌려준다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 5));
            최고_기록을_다시_센다(bench);
            운동을_남긴다(bench, WorkoutFixture.STARTED_AT.plusSeconds(86400), 중량_세트("120.00", 5));

            // when
            List<PersonalRecord> renewed = 최고_기록을_다시_센다(bench);

            // then
            assertThat(renewed).hasSize(1);
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getEstimatedOneRepMax)
                    .isEqualTo(new BigDecimal("140.00"));
        }

        @Test
        void 지난_기록과_같으면_갈아치운_기록이_없다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 5));
            최고_기록을_다시_센다(bench);
            운동을_남긴다(bench, WorkoutFixture.STARTED_AT.plusSeconds(86400), 중량_세트("100.00", 5));

            // when
            List<PersonalRecord> renewed = 최고_기록을_다시_센다(bench);

            // then
            assertThat(renewed).isEmpty();
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getEstimatedOneRepMax)
                    .isEqualTo(new BigDecimal("116.67"));
        }
    }

    @Nested
    class 중량_종목은_추정_1RM_과_실제_1RM_을_따로_남긴다 {

        @Test
        void 가벼워도_많이_들었으면_그_세트가_최고_기록이_된다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 1), 중량_세트("80.00", 10));

            // when
            List<PersonalRecord> renewed = 최고_기록을_다시_센다(bench);

            // then
            assertThat(renewed).singleElement()
                    .extracting(PersonalRecord::weight, PersonalRecord::reps,
                            PersonalRecord::estimatedOneRepMax)
                    .containsExactly(new BigDecimal("80.00"), 10, new BigDecimal("106.67"));
        }

        @Test
        void 실제로_한_번_들어_올린_중량은_따로_남는다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 1), 중량_세트("80.00", 10));

            // when
            최고_기록을_다시_센다(bench);

            // then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getOneRepMax)
                    .isEqualTo(new BigDecimal("100.00"));
        }

        @Test
        void 한_번_들어_올린_적이_없으면_실제_1RM_은_비어_있다() {
            // given
            운동을_남긴다(bench, 중량_세트("80.00", 10));

            // when
            최고_기록을_다시_센다(bench);

            // then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getOneRepMax)
                    .isNull();
        }
    }

    @Nested
    class 종목_유형마다_견주는_값이_다르다 {

        @Test
        void 맨몸_종목은_횟수가_가장_많은_세트가_최고_기록이다() {
            // given
            Exercise pullUp = ExercisePersister.persistPullUp(em, bench.equipmentId());
            운동을_남긴다(pullUp,
                    new NewWorkoutSet(BigDecimal.ZERO, 12, 0, 60),
                    new NewWorkoutSet(BigDecimal.ZERO, 15, 0, 60));

            // when
            최고_기록을_다시_센다(pullUp);

            // then
            assertThat(최고_기록(pullUp)).get()
                    .extracting(PersonalRecordEntity::getReps, PersonalRecordEntity::getEstimatedOneRepMax)
                    .containsExactly(15, null);
        }

        @Test
        void 시간_종목은_가장_오래_버틴_세트가_최고_기록이다() {
            // given
            Exercise plank = ExercisePersister.persistPlank(em, bench.equipmentId());
            운동을_남긴다(plank,
                    new NewWorkoutSet(BigDecimal.ZERO, 0, 60, 60),
                    new NewWorkoutSet(BigDecimal.ZERO, 0, 90, 60));

            // when
            최고_기록을_다시_센다(plank);

            // then
            assertThat(최고_기록(plank)).get()
                    .extracting(PersonalRecordEntity::getDuration)
                    .isEqualTo(90);
        }

        @Test
        void 비워_둔_세트뿐이면_최고_기록이_생기지_않는다() {
            // given
            운동을_남긴다(bench, 중량_세트("0.00", 0));

            // when
            List<PersonalRecord> renewed = 최고_기록을_다시_센다(bench);

            // then
            assertThat(renewed).isEmpty();
            assertThat(최고_기록(bench)).isEmpty();
        }
    }

    @Nested
    class 기록이_사라지면_최고_기록을_다시_세운다 {

        @Test
        void 최고_기록을_쥐고_있던_운동을_지우면_그_전_기록으로_돌아간다() {
            // given
            UUID first = 운동을_남긴다(bench, 중량_세트("100.00", 5));
            최고_기록을_다시_센다(bench);
            UUID best = 운동을_남긴다(bench, WorkoutFixture.STARTED_AT.plusSeconds(86400),
                    중량_세트("120.00", 5));
            최고_기록을_다시_센다(bench);

            // when
            personalRecordManager.deleteAll(ownerId, Set.of(bench.id()));
            workoutManager.delete(workoutFinder.read(best));
            최고_기록을_다시_센다(bench);

            // then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecordEntity::getSetId, PersonalRecordEntity::getEstimatedOneRepMax)
                    .containsExactly(첫_세트_id(first), new BigDecimal("116.67"));
        }

        @Test
        void 남은_기록이_없으면_최고_기록도_사라진다() {
            // given
            UUID only = 운동을_남긴다(bench, 중량_세트("100.00", 5));
            최고_기록을_다시_센다(bench);

            // when
            personalRecordManager.deleteAll(ownerId, Set.of(bench.id()));
            workoutManager.delete(workoutFinder.read(only));
            최고_기록을_다시_센다(bench);

            // then
            assertThat(최고_기록(bench)).isEmpty();
        }
    }
}
