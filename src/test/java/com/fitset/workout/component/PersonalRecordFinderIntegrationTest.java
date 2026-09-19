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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PersonalRecordFinderIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    PersonalRecordFinder personalRecordFinder;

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
        em.clear();

        return workoutId;
    }

    private UUID 운동을_남긴다(Exercise exercise, NewWorkoutSet... sets) {
        return 운동을_남긴다(exercise, WorkoutFixture.STARTED_AT, sets);
    }

    private Optional<PersonalRecord> 최고_기록(Exercise exercise) {
        return personalRecordFinder.findAllOwnedBy(ownerId, List.of(exercise)).stream().findFirst();
    }

    private UUID 첫_세트_id(UUID workoutId) {
        return workoutFinder.read(workoutId).exercises().getFirst().sets().getFirst().id();
    }

    @Nested
    class 종목별_최고_기록은_남긴_세트에서_바로_나온다 {

        @Test
        void 세트가_하나뿐이면_그_세트가_최고_기록이다() {
            // given
            UUID workoutId = 운동을_남긴다(bench, 중량_세트("100.00", 5));

            // when & then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecord::recordValue, PersonalRecord::setId)
                    .containsExactly(new BigDecimal("116.67"), 첫_세트_id(workoutId));
        }

        @Test
        void 여러_운동에_걸쳐_있어도_가장_높은_세트를_고른다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 5));
            운동을_남긴다(bench, WorkoutFixture.STARTED_AT.plusSeconds(86400), 중량_세트("120.00", 5));

            // when & then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecord::recordValue)
                    .isEqualTo(new BigDecimal("140.00"));
        }

        @Test
        void 기록한_적이_없으면_비어_있다() {
            assertThat(최고_기록(bench)).isEmpty();
        }

        @Test
        void 비워_둔_세트뿐이면_최고_기록이_없다() {
            // given
            운동을_남긴다(bench, new NewWorkoutSet(null, null, null, 60));

            // when & then
            assertThat(최고_기록(bench)).isEmpty();
        }

        @Test
        void 남의_기록은_섞이지_않는다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 5));
            ownerId = UUID.randomUUID();

            // when & then
            assertThat(최고_기록(bench)).isEmpty();
        }
    }

    @Nested
    class 중량_종목은_추정_1RM_으로_견준다 {

        @Test
        void 가벼워도_많이_들었으면_그_세트가_최고_기록이_된다() {
            // given
            운동을_남긴다(bench, 중량_세트("100.00", 1), 중량_세트("80.00", 10));

            // when & then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecord::weight, PersonalRecord::reps, PersonalRecord::oneRepMax)
                    .containsExactly(new BigDecimal("80.00"), 10, new BigDecimal("106.67"));
        }
    }

    @Nested
    class 종목_유형마다_견주는_값이_다르다 {

        @Test
        void 맨몸_종목은_횟수가_가장_많은_세트가_최고_기록이다() {
            // given
            Exercise pullUp = ExercisePersister.persistPullUp(em, bench.equipmentId());
            운동을_남긴다(pullUp,
                    new NewWorkoutSet(null, 12, null, 60),
                    new NewWorkoutSet(null, 15, null, 60));

            // when & then
            assertThat(최고_기록(pullUp)).get()
                    .extracting(PersonalRecord::reps, PersonalRecord::weight, PersonalRecord::oneRepMax)
                    .containsExactly(15, null, null);
        }

        @Test
        void 시간_종목은_가장_오래_버틴_세트가_최고_기록이다() {
            // given
            Exercise plank = ExercisePersister.persistPlank(em, bench.equipmentId());
            운동을_남긴다(plank,
                    new NewWorkoutSet(null, null, 60, 60),
                    new NewWorkoutSet(null, null, 90, 60));

            // when & then
            assertThat(최고_기록(plank)).get()
                    .extracting(PersonalRecord::duration, PersonalRecord::reps)
                    .containsExactly(90, null);
        }
    }

    @Nested
    class 기록이_사라지면_최고_기록도_따라_사라진다 {

        @Test
        void 최고_기록을_쥐고_있던_운동을_지우면_그_전_기록으로_돌아간다() {
            // given
            UUID first = 운동을_남긴다(bench, 중량_세트("100.00", 5));
            UUID best = 운동을_남긴다(bench, WorkoutFixture.STARTED_AT.plusSeconds(86400),
                    중량_세트("120.00", 5));

            // when
            workoutManager.delete(workoutFinder.read(best));

            // then
            assertThat(최고_기록(bench)).get()
                    .extracting(PersonalRecord::setId, PersonalRecord::recordValue)
                    .containsExactly(첫_세트_id(first), new BigDecimal("116.67"));
        }
    }
}
