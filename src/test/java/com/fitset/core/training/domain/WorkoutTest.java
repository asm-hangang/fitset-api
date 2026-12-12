package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("운동 기록")
class WorkoutTest {

    @Nested
    @DisplayName("소모 칼로리를 계산할 때")
    class Calories {

        @Test
        @DisplayName("체중 70kg 으로 1시간 운동하면 245kcal 이다")
        void burns245KcalFor70KgOneHour() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            // when & then
            assertThat(workout.calories(new BigDecimal("70"))).isEqualTo(245);
        }

        @Test
        @DisplayName("소수점은 반올림한다")
        void roundsDecimal() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3150);

            // when & then
            assertThat(workout.calories(new BigDecimal("72.4"))).isEqualTo(222);
        }
    }

    @Nested
    @DisplayName("세트 수를 셀 때")
    class SetCount {

        @Test
        @DisplayName("종목마다 세트를 더한다")
        void sumsSetsAcrossExercises() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(UUID.randomUUID())
                    .addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            WorkoutExercise second = workout.addExercise(UUID.randomUUID());
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 90);
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 0);

            // when & then
            assertThat(workout.setCount()).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("총 볼륨을 계산할 때")
    class TotalVolume {

        private final Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");

        private Workout emptyWorkout() {
            return new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
        }

        @Test
        @DisplayName("세트를 더할 때마다 쌓인다")
        void accumulatesOnEachSet() {
            // given
            Workout workout = emptyWorkout();
            workout.addExercise(UUID.randomUUID())
                    .addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            WorkoutExercise second = workout.addExercise(UUID.randomUUID());
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 90);
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 0);

            // when & then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("1240");
        }

        @Test
        @DisplayName("중량이나 횟수가 없는 세트는 더하지 않는다")
        void skipsSetsWithoutWeightOrReps() {
            // given
            Workout workout = emptyWorkout();
            WorkoutExercise exercise = workout.addExercise(UUID.randomUUID());
            exercise.addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);
            exercise.addSet(ExerciseType.DURATION, null, null, 45, 60);

            // when & then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("다른 기록으로 바꾸면 바꾼 기록의 세트로 다시 센다")
        void recountsFromReplacedSets() {
            // given
            Workout workout = emptyWorkout();
            workout.addExercise(UUID.randomUUID())
                    .addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            workout.editBy(workout.getUserId())
                    .update(
                            null,
                            workout.getStartedAt(),
                            workout.getEndedAt(),
                            workout.getActiveDuration(),
                            List.of(new WorkoutExercise.Spec(
                                    UUID.randomUUID(),
                                    ExerciseType.WEIGHT_AND_REPS,
                                    List.of(new WorkoutExercise.SetSpec(new BigDecimal("100"), 5, null, 90)))));

            // then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("500");
        }
    }

    @Nested
    @DisplayName("다른 기록으로 바꿀 때")
    class Update {
        @Test
        @DisplayName("종목과 세트 목록은 외부에서 직접 수정할 수 없다")
        void protectsCollections() {
            Workout workout = emptyWorkout();
            WorkoutExercise exercise = workout.addExercise(UUID.randomUUID());
            exercise.addSet(ExerciseType.REPS_ONLY, null, 5, null, 0);
            assertThatThrownBy(() -> workout.getExercises().clear()).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> exercise.getSets().clear()).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("새 세트가 잘못되면 기존 종목과 볼륨을 유지한다")
        void preservesExercisesOnFailure() {
            Workout workout = emptyWorkout();
            WorkoutExercise original = workout.addExercise(UUID.randomUUID());
            original.addSet(ExerciseType.WEIGHT_AND_REPS, BigDecimal.TEN, 5, null, 0);
            var invalid = new WorkoutExercise.Spec(
                    UUID.randomUUID(),
                    ExerciseType.REPS_ONLY,
                    List.of(
                            new WorkoutExercise.SetSpec(null, 5, null, 0),
                            new WorkoutExercise.SetSpec(null, -1, null, 0)));
            assertThatThrownBy(() -> workout.editBy(workout.getUserId())
                            .update(
                                    null,
                                    workout.getStartedAt(),
                                    workout.getEndedAt(),
                                    workout.getActiveDuration(),
                                    List.of(invalid)))
                    .isInstanceOf(FitsetErrorResponseException.class);
            assertThat(workout.getExercises()).containsExactly(original);
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("50");
        }

        @Test
        @DisplayName("수정할 종목이 정확히 100개이면 모두 반영한다")
        void acceptsHundredExercises() {
            Workout workout = emptyWorkout();
            var replacement = new WorkoutExercise.Spec(
                    UUID.randomUUID(), ExerciseType.REPS_ONLY, List.of(new WorkoutExercise.SetSpec(null, 5, null, 0)));

            workout.editBy(workout.getUserId())
                    .update(
                            null,
                            workout.getStartedAt(),
                            workout.getEndedAt(),
                            workout.getActiveDuration(),
                            Collections.nCopies(100, replacement));

            assertThat(workout.getExercises()).hasSize(100);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 101})
        @DisplayName("수정할 종목이 없거나 100개를 넘으면 기존 종목과 볼륨을 유지한다")
        void rejectsInvalidExerciseCount(int count) {
            Workout workout = emptyWorkout();
            WorkoutExercise original = workout.addExercise(UUID.randomUUID());
            original.addSet(ExerciseType.WEIGHT_AND_REPS, BigDecimal.TEN, 5, null, 0);
            var replacement = new WorkoutExercise.Spec(
                    UUID.randomUUID(), ExerciseType.REPS_ONLY, List.of(new WorkoutExercise.SetSpec(null, 5, null, 0)));

            assertThatThrownBy(() -> workout.editBy(workout.getUserId())
                            .update(
                                    null,
                                    workout.getStartedAt(),
                                    workout.getEndedAt(),
                                    workout.getActiveDuration(),
                                    Collections.nCopies(count, replacement)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.getExercises()).containsExactly(original);
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("50");
        }

        private Workout emptyWorkout() {
            return new Workout(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    WorkoutFixture.STARTED_AT,
                    WorkoutFixture.ENDED_AT,
                    WorkoutFixture.ACTIVE_DURATION_SECONDS);
        }

        @Test
        @DisplayName("바꾼 기록의 세트가 비교값을 그대로 가져온다")
        void keepsRecordValueOfReplacedSets() {
            // given
            Workout workout = emptyWorkout();
            workout.editBy(workout.getUserId())
                    .update(
                            null,
                            workout.getStartedAt(),
                            workout.getEndedAt(),
                            workout.getActiveDuration(),
                            List.of(new WorkoutExercise.Spec(
                                    UUID.randomUUID(),
                                    ExerciseType.REPS_ONLY,
                                    List.of(new WorkoutExercise.SetSpec(null, 12, 40, 60)))));

            // then
            assertThat(workout.getExercises().getFirst().getSets().getFirst().getRecordValue())
                    .isEqualByComparingTo("12");
        }
    }

    @Nested
    @DisplayName("심박 요약을 기록할 때")
    class HeartRate {
        @Test
        @DisplayName("두 번째 요약은 저장 전에 거절한다")
        void rejectsDuplicateSummary() {
            Workout workout = new Workout(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    WorkoutFixture.STARTED_AT,
                    WorkoutFixture.ENDED_AT,
                    WorkoutFixture.ACTIVE_DURATION_SECONDS);
            var first = WorkoutFixture.heartRate(workout);
            assertThatThrownBy(() -> WorkoutFixture.heartRate(workout))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.heartRate()).isSameAs(first);
        }
    }

    @Nested
    @DisplayName("지웠는지 확인할 때")
    class VerifyNotDeleted {

        @Test
        @DisplayName("지웠으면 WORKOUT_DELETED 예외가 발생한다")
        void workoutDeletedWhenDeleted() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());
            workout.deleteBy(workout.getUserId());

            // when & then
            assertThatThrownBy(workout::verifyNotDeleted)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
        }

        @Test
        @DisplayName("지우지 않았으면 통과한다")
        void passesWhenNotDeleted() {
            // given
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            // when & then
            assertThatCode(workout::verifyNotDeleted).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("근육을 접을 때")
    class Muscles {

        @Test
        @DisplayName("종목 순서대로 주동 근육을 모으고 주동에 있는 근육은 보조에서 뺀다")
        void collectsPrimaryInOrderAndExcludesFromSecondary() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");
            Workout workout = new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(benchId).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            workout.addExercise(dipsId).addSet(ExerciseType.REPS_ONLY, null, 12, null, 0);
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(List.of(
                    ExerciseFixture.withMuscles(benchId, List.of(chestId), List.of(tricepsId, shoulderId)),
                    ExerciseFixture.withMuscles(dipsId, List.of(tricepsId), List.of(chestId))));
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(chestId),
                    MuscleCategoryFixture.tricepsEntity(tricepsId),
                    MuscleCategoryFixture.shoulderEntity(shoulderId));

            // when & then
            assertThat(workout.primaryMuscles(exerciseMuscles, muscles))
                    .extracting(MuscleCategory::getId)
                    .containsExactly(chestId, tricepsId);
            assertThat(workout.secondaryMuscles(exerciseMuscles, muscles))
                    .extracting(MuscleCategory::getId)
                    .containsExactly(shoulderId);
        }
    }

    @Nested
    @DisplayName("근육별 활성화도를 계산할 때")
    class MuscleActivations {

        @Test
        @DisplayName("세트 수에 주동은 1, 보조는 0.5 를 곱해 근육별로 더한다")
        void weightsPrimaryOneSecondaryHalfPerMuscle() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");
            Workout workout = new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            WorkoutExercise bench = workout.addExercise(benchId);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            workout.addExercise(dipsId).addSet(ExerciseType.REPS_ONLY, null, 12, null, 0);
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(List.of(
                    ExerciseFixture.withMuscles(benchId, List.of(chestId), List.of(tricepsId, shoulderId)),
                    ExerciseFixture.withMuscles(dipsId, List.of(tricepsId), List.of(chestId))));

            // when
            Map<UUID, Integer> activations = workout.muscleActivations(exerciseMuscles);

            // then
            assertThat(activations)
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            chestId, 100,
                            tricepsId, 71,
                            shoulderId, 43));
        }
    }

    @Nested
    @DisplayName("제목을 만들 때")
    class Title {

        private final UUID benchId = UUID.randomUUID();
        private final UUID chestId = UUID.randomUUID();
        private final UUID tricepsId = UUID.randomUUID();

        private Workout workoutOf(Instant startedAt) {
            Workout workout = new Workout(
                    UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(benchId).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);

            return workout;
        }

        @ParameterizedTest
        @CsvSource({
            "2026-07-02T18:30:00Z, 금요일 새벽 가슴·삼두 운동",
            "2026-07-03T00:00:00Z, 금요일 아침 가슴·삼두 운동",
            "2026-07-03T03:00:00Z, 금요일 오후 가슴·삼두 운동",
            "2026-07-03T09:00:00Z, 금요일 저녁 가슴·삼두 운동",
            "2026-07-03T13:30:00Z, 금요일 밤 가슴·삼두 운동",
            "2026-07-04T22:00:00Z, 일요일 아침 가슴·삼두 운동",
        })
        @DisplayName("KST 기준 요일과 시간대를 붙인다")
        void attachesKstWeekdayAndTimeOfDay(String startedAt, String expected) {
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(
                    List.of(ExerciseFixture.withMuscles(benchId, List.of(chestId, tricepsId), List.of())));
            List<MuscleCategory> muscles =
                    List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId));

            assertThat(workoutOf(Instant.parse(startedAt)).title(exerciseMuscles, muscles))
                    .isEqualTo(expected);
        }

        @Test
        @DisplayName("주동 근육이 없으면 근육 없이 만든다")
        void omitsMuscleWhenNoPrimary() {
            assertThat(workoutOf(Instant.parse("2026-07-03T09:00:00Z"))
                            .title(new ExerciseMuscles(List.of()), List.of()))
                    .isEqualTo("금요일 저녁 운동");
        }
    }

    @Nested
    @DisplayName("종목을 담을 때")
    class AddExercise {

        @Test
        @DisplayName("백한 번째 종목은 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestOnHundredFirstExercise() {
            Workout workout = new Workout(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
            for (int i = 0; i < 100; i++) {
                workout.addExercise(UUID.randomUUID());
            }

            assertThatThrownBy(() -> workout.addExercise(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("세트를 담을 때")
    class AddSet {

        @Test
        @DisplayName("백한 번째 세트는 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestOnHundredFirstSet() {
            WorkoutExercise exercise = new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            Instant.parse("2026-07-03T09:00:00Z"),
                            Instant.parse("2026-07-03T10:05:00Z"),
                            3600)
                    .addExercise(UUID.randomUUID());
            for (int i = 0; i < 100; i++) {
                exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60);
            }

            assertThatThrownBy(
                            () -> exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("기록값을 정할 때")
    class RecordValues {

        private WorkoutExercise exerciseOf() {
            return new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            Instant.parse("2026-07-03T09:00:00Z"),
                            Instant.parse("2026-07-03T10:05:00Z"),
                            3600)
                    .addExercise(UUID.randomUUID());
        }

        @Test
        @DisplayName("실제 운동 시간이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeActiveDuration() {
            assertThatThrownBy(() -> new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            Instant.parse("2026-07-03T09:00:00Z"),
                            Instant.parse("2026-07-03T10:05:00Z"),
                            -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("무게가 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeWeight() {
            assertThatThrownBy(() ->
                            exerciseOf().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("-1.00"), 10, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("횟수가 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeReps() {
            assertThatThrownBy(() ->
                            exerciseOf().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), -1, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("휴식 시간이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeRest() {
            assertThatThrownBy(() ->
                            exerciseOf().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("버틴 시간이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeDuration() {
            assertThatThrownBy(() -> exerciseOf().addSet(ExerciseType.DURATION, null, null, -1, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("값이 없으면 통과한다")
        void passesWhenValuesMissing() {
            assertThatCode(() -> exerciseOf().addSet(ExerciseType.WEIGHT_AND_REPS, null, null, null, 0))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("소유자를 확인할 때")
    class VerifyOwner {

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            assertThatThrownBy(() -> workout.editBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThatThrownBy(() -> workout.deleteBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.getDeletedAt()).isNull();
        }

        @Test
        @DisplayName("소유자가 요청하면 통과한다")
        void passesWhenOwner() {
            UUID ownerId = UUID.randomUUID();
            Workout workout = WorkoutFixture.benchWorkoutEntity(ownerId, null, UUID.randomUUID());

            assertThatCode(() -> workout.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("운동 기간을 검사할 때")
    class Period {

        private final Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");

        @Test
        @DisplayName("끝난 시각이 시작보다 이르면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenEndedBeforeStarted() {
            assertThatThrownBy(() -> new Workout(
                            UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.minusSeconds(1), 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("실제 운동 시간이 기간보다 길면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenActiveDurationExceedsPeriod() {
            assertThatThrownBy(() -> new Workout(
                            UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3601))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("실제 운동 시간이 기간과 같으면 통과한다")
        void passesWhenActiveDurationEqualsPeriod() {
            assertThatCode(() -> new Workout(
                            UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3600))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("기간이 24시간이면 통과하고 1초라도 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenPeriodOverTwentyFourHours() {
            assertThatCode(() -> new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            startedAt,
                            startedAt.plus(Duration.ofHours(24)),
                            3600))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            startedAt,
                            startedAt.plus(Duration.ofHours(24)).plusSeconds(1),
                            3600))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("끝난 시각이 지금보다 5분 넘게 뒤면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenEndedInFuture() {
            Instant now = Instant.now();

            assertThatCode(() -> new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            now.minusSeconds(3600),
                            now.plus(Duration.ofMinutes(4)),
                            3600))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> new Workout(
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            null,
                            now.minusSeconds(3600),
                            now.plus(Duration.ofMinutes(6)),
                            3600))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("쉰 시간을 계산할 때")
    class Pause {

        @Test
        @DisplayName("한 시간 오 분 중 한 시간 운동했으면 오 분 쉬었다")
        void fiveMinutesPauseInHourAndFive() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            assertThat(workout.pause()).isEqualTo(300);
        }
    }

    @Nested
    @DisplayName("최고 중량을 고를 때")
    class MaxWeight {

        private Workout workoutOf() {
            return new Workout(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
        }

        @Test
        @DisplayName("종목을 가로질러 가장 무거운 무게를 고른다")
        void picksHeaviestAcrossExercises() {
            Workout workout = workoutOf();
            WorkoutExercise bench = workout.addExercise(UUID.randomUUID());
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("80.00"), 5, null, 60);
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);

            assertThat(workout.maxWeight()).isEqualByComparingTo("80.00");
        }

        @Test
        @DisplayName("무게를 적은 세트가 없으면 비어 있다")
        void emptyWhenNoWeightedSet() {
            Workout workout = workoutOf();
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.DURATION, null, null, 60, 0);

            assertThat(workout.maxWeight()).isNull();
        }
    }

    @Nested
    @DisplayName("종목 id 를 모을 때")
    class ExerciseIds {

        @Test
        @DisplayName("같은 종목을 두 번 했어도 한 번만 담는다")
        void containsExerciseOnceDespiteRepeat() {
            UUID benchPressId = UUID.randomUUID();
            UUID squatId = UUID.randomUUID();
            Workout workout = new Workout(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"),
                    3600);
            workout.addExercise(benchPressId);
            workout.addExercise(squatId);
            workout.addExercise(benchPressId);

            assertThat(workout.exerciseIds()).containsExactlyInAnyOrder(benchPressId, squatId);
        }
    }
}
