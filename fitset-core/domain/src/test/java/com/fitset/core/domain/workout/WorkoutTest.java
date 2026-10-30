package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WorkoutTest {

    @Nested
    class 소모_칼로리는_MET_과_체중과_실제_운동_시간으로_계산한다 {

        @Test
        void 체중_70kg_으로_1시간_운동하면_245kcal() {
            // given
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThat(workout.calories(new BigDecimal("70"))).isEqualTo(245);
        }

        @Test
        void 소수점은_반올림한다() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3150);

            // when & then
            assertThat(workout.calories(new BigDecimal("72.4"))).isEqualTo(222);
        }
    }

    @Nested
    class 세트_수는_모든_종목의_세트를_더한다 {

        @Test
        void 종목마다_세트를_더한다() {
            // given
            Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            WorkoutExercise second = workout.addExercise(UUID.randomUUID());
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 90);
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 0);

            // when & then
            assertThat(workout.setCount()).isEqualTo(3);
        }
    }

    @Nested
    class 총_볼륨은_중량과_횟수를_곱해_모든_세트를_더한다 {

        private final Instant startedAt = Instant.parse("2026-07-20T10:12:00Z");

        private Workout 빈_운동_기록() {
            return new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
        }

        @Test
        void 세트를_더할_때마다_쌓인다() {
            // given
            Workout workout = 빈_운동_기록();
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            WorkoutExercise second = workout.addExercise(UUID.randomUUID());
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 90);
            second.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("40"), 8, null, 0);

            // when & then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("1240");
        }

        @Test
        void 중량이나_횟수가_없는_세트는_더하지_않는다() {
            // given
            Workout workout = 빈_운동_기록();
            WorkoutExercise exercise = workout.addExercise(UUID.randomUUID());
            exercise.addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);
            exercise.addSet(ExerciseType.DURATION, null, null, 45, 60);

            // when & then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("0");
        }

        @Test
        void 다른_기록으로_바꾸면_바꾼_기록의_세트로_다시_센다() {
            // given
            Workout workout = 빈_운동_기록();
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60"), 10, null, 90);
            Workout source = 빈_운동_기록();
            source.addExercise(UUID.randomUUID()).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("100"), 5, null, 90);

            // when
            workout.replaceWith(source);

            // then
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("500");
        }
    }

    @Nested
    class 다른_기록으로_바꿔도_세트의_최고_기록_비교값은_그대로다 {

        private Workout 빈_운동_기록() {
            return new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT, WorkoutFixture.ACTIVE_DURATION_SECONDS);
        }

        @Test
        void 바꾼_기록의_세트가_비교값을_그대로_가져온다() {
            // given
            Workout workout = 빈_운동_기록();
            Workout source = 빈_운동_기록();
            source.addExercise(UUID.randomUUID()).addSet(ExerciseType.REPS_ONLY, null, 12, 40, 60);

            // when
            workout.replaceWith(source);

            // then
            assertThat(workout.getExercises().getFirst().getSets().getFirst().getRecordValue())
                    .isEqualByComparingTo("12");
        }
    }

    @Nested
    class 지운_운동_기록은_다시_만들_수_없다 {

        @Test
        void 지웠으면_WORKOUT_DELETED_예외() {
            // given
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());
            workout.delete();

            // when & then
            assertThatThrownBy(workout::verifyNotDeleted)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
        }

        @Test
        void 지우지_않았으면_통과한다() {
            // given
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThatCode(workout::verifyNotDeleted).doesNotThrowAnyException();
        }
    }

    @Nested
    class 루틴을_지우면_그_루틴으로_한_기록은_루틴_연결을_푼다 {

        @Test
        void 루틴_참조가_비고_수정_시각이_찍힌다() {
            // given
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"));

            // when
            workout.unlinkRoutine();

            // then
            assertThat(workout.getRoutineId()).isNull();
            assertThat(workout.getUpdatedAt()).isNotNull();
        }
    }

    @Nested
    class 근육은_종목별_근육을_주동과_보조로_접는다 {

        @Test
        void 종목_순서대로_주동_근육을_모으고_주동에_있는_근육은_보조에서_뺀다() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            workout.addExercise(benchId).addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            workout.addExercise(dipsId).addSet(ExerciseType.REPS_ONLY, null, 12, null, 0);
            ExerciseMuscles exerciseMuscles = new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchId, tricepsId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(benchId, shoulderId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(dipsId, tricepsId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(dipsId, chestId, MuscleRole.SECONDARY)));
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(chestId),
                    MuscleCategoryFixture.tricepsEntity(tricepsId),
                    MuscleCategoryFixture.shoulderEntity(shoulderId));

            // when & then
            assertThat(workout.primaryMuscles(exerciseMuscles, muscles)).extracting(MuscleCategory::getId)
                    .containsExactly(chestId, tricepsId);
            assertThat(workout.secondaryMuscles(exerciseMuscles, muscles)).extracting(MuscleCategory::getId)
                    .containsExactly(shoulderId);
        }
    }

    @Nested
    class 근육별_활성화도는_가장_많이_쓴_근육을_100으로_둔_상대값이다 {

        @Test
        void 세트_수에_주동은_1_보조는_0_5를_곱해_근육별로_더한다() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
            WorkoutExercise bench = workout.addExercise(benchId);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 0);
            workout.addExercise(dipsId).addSet(ExerciseType.REPS_ONLY, null, 12, null, 0);
            ExerciseMuscles exerciseMuscles = new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchId, tricepsId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(benchId, shoulderId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(dipsId, tricepsId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(dipsId, chestId, MuscleRole.SECONDARY)));

            // when
            Map<UUID, Integer> activations = workout.muscleActivations(exerciseMuscles);

            // then
            assertThat(activations).containsExactlyInAnyOrderEntriesOf(Map.of(
                    chestId, 100,
                    tricepsId, 71,
                    shoulderId, 43));
        }
    }

    @Nested
    class 제목은_요일_시간대_주동근육으로_만든다 {

        private final UUID benchId = UUID.randomUUID();
        private final UUID chestId = UUID.randomUUID();
        private final UUID tricepsId = UUID.randomUUID();

        private Workout 기록(Instant startedAt) {
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null, startedAt, startedAt.plusSeconds(3600), 3000);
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
        void KST_기준_요일과_시간대를_붙인다(String startedAt, String expected) {
            ExerciseMuscles exerciseMuscles = new ExerciseMuscles(List.of(
                    new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchId, tricepsId, MuscleRole.PRIMARY)));
            List<MuscleCategory> muscles =
                    List.of(MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId));

            assertThat(기록(Instant.parse(startedAt)).title(exerciseMuscles, muscles)).isEqualTo(expected);
        }

        @Test
        void 주동_근육이_없으면_근육_없이_만든다() {
            assertThat(기록(Instant.parse("2026-07-03T09:00:00Z")).title(new ExerciseMuscles(List.of()), List.of()))
                    .isEqualTo("금요일 저녁 운동");
        }
    }

    @Nested
    class 운동_기록은_종목을_100개까지_담는다 {

        @Test
        void 백한_번째_종목은_INVALID_REQUEST_예외() {
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600);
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
    class 종목은_세트를_100개까지_담는다 {

        @Test
        void 백한_번째_세트는_INVALID_REQUEST_예외() {
            WorkoutExercise exercise = new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600)
                    .addExercise(UUID.randomUUID());
            for (int i = 0; i < 100; i++) {
                exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60);
            }

            assertThatThrownBy(() -> exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 기록값은_음수가_아니면_된다 {

        private WorkoutExercise 종목() {
            return new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600)
                    .addExercise(UUID.randomUUID());
        }

        @Test
        void 실제_운동_시간이_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 무게가_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("-1.00"), 10, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 횟수가_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), -1, null, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 휴식_시간이_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 버틴_시간이_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(ExerciseType.DURATION, null, null, -1, 60))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 값이_없으면_통과한다() {
            assertThatCode(() -> 종목().addSet(ExerciseType.WEIGHT_AND_REPS, null, null, null, 0)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 사용자는_본인_운동_기록만_볼_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Workout workout = WorkoutFixture.benchWorkout(ownerId, UUID.randomUUID());

            assertThatCode(() -> workout.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 운동은_시작보다_늦게_끝나고_실제_운동_시간은_운동한_기간을_넘지_않는다 {

        private final Instant startedAt = Instant.parse("2026-07-03T09:00:00Z");

        @Test
        void 끝난_시각이_시작보다_이르면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    startedAt, startedAt.minusSeconds(1), 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 실제_운동_시간이_기간보다_길면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    startedAt, startedAt.plusSeconds(3600), 3601))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 실제_운동_시간이_기간과_같으면_통과한다() {
            assertThatCode(() -> new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    startedAt, startedAt.plusSeconds(3600), 3600))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class 쉰_시간은_운동한_기간에서_실제_운동_시간을_뺀다 {

        @Test
        void 한_시간_오_분_중_한_시간_운동했으면_오_분_쉬었다() {
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            assertThat(workout.pause()).isEqualTo(300);
        }
    }

    @Nested
    class 최고_중량은_모든_종목의_세트_중_가장_무거운_무게다 {

        private Workout 기록() {
            return new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600);
        }

        @Test
        void 종목을_가로질러_가장_무거운_무게를_고른다() {
            Workout workout = 기록();
            WorkoutExercise bench = workout.addExercise(UUID.randomUUID());
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, null, 60);
            bench.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("80.00"), 5, null, 60);
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);

            assertThat(workout.maxWeight()).isEqualByComparingTo("80.00");
        }

        @Test
        void 무게를_적은_세트가_없으면_비어_있다() {
            Workout workout = 기록();
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.DURATION, null, null, 60, 0);

            assertThat(workout.maxWeight()).isNull();
        }
    }

    @Nested
    class 기록의_종목은_겹치지_않게_모은다 {

        @Test
        void 같은_종목을_두_번_했어도_한_번만_담는다() {
            UUID benchPressId = UUID.randomUUID();
            UUID squatId = UUID.randomUUID();
            Workout workout = new Workout(UUID.randomUUID(), UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"), 3600);
            workout.addExercise(benchPressId);
            workout.addExercise(squatId);
            workout.addExercise(benchPressId);

            assertThat(workout.exerciseIds()).containsExactlyInAnyOrder(benchPressId, squatId);
        }
    }
}
