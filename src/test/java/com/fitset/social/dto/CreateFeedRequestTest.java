package com.fitset.social.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.domain.FeedMuscle;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerExerciseRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerSetRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreateFeedRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 공유_요청은_운동_기록_식별자를_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new CreateFeedRequest(UUID.randomUUID(), null, null, null))).isEmpty();
        }

        @Test
        void 식별자가_없으면_거른다() {
            assertThat(VALIDATOR.validate(new CreateFeedRequest(null, null, null, null))).isNotEmpty();
        }

        @Test
        void 한마디가_500자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(new CreateFeedRequest(UUID.randomUUID(), "가".repeat(501), null, null)))
                    .isNotEmpty();
        }
    }

    @Nested
    class 공유_옵션을_비우면_전체_공개로_무게를_보이게_올린다 {

        @Test
        void 공개_범위와_무게_숨기기를_비우면_기본값을_채운다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), null, null);

            assertThat(feed.getVisibility()).isEqualTo(FeedVisibility.PUBLIC);
            assertThat(feed.isHideWeight()).isFalse();
            assertThat(feed.getContent()).isNull();
        }

        @Test
        void 고른_옵션은_그대로_담는다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.FOLLOWERS, true);

            assertThat(feed.getVisibility()).isEqualTo(FeedVisibility.FOLLOWERS);
            assertThat(feed.isHideWeight()).isTrue();
        }
    }

    @Nested
    class 공유_요청은_기록의_종목별_근육을_주동과_보조로_접는다 {

        @Test
        void 종목_순서대로_주동_근육을_모으고_주동에_있는_근육은_보조에서_뺀다() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Workout workout = new CreateWorkoutRequest(UUID.randomUUID(), null,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:00:00Z"), 3000,
                    List.of(new InnerExerciseRequest(benchId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, 0, 0))),
                            new InnerExerciseRequest(dipsId, List.of(new InnerSetRequest(null, 12, 0, 0)))))
                    .toWorkout(UUID.randomUUID());
            List<ExerciseMuscle> exerciseMuscles = List.of(
                    new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(benchId, tricepsId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(benchId, shoulderId, MuscleRole.SECONDARY),
                    new ExerciseMuscle(dipsId, tricepsId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(dipsId, chestId, MuscleRole.SECONDARY));
            List<Muscle> muscles = List.of(
                    MuscleFixture.chestEntity(chestId),
                    MuscleFixture.tricepsEntity(tricepsId),
                    MuscleFixture.shoulderEntity(shoulderId));

            // when
            Feed feed = new CreateFeedRequest(null, null, null, null).toFeed(workout, exerciseMuscles, muscles);

            // then
            assertThat(feed.primaryMuscles()).extracting(FeedMuscle::getMuscleId).containsExactly(chestId, tricepsId);
            assertThat(feed.secondaryMuscles()).extracting(FeedMuscle::getMuscleId).containsExactly(shoulderId);
            assertThat(feed.getTitle()).isEqualTo("금요일 저녁 가슴·삼두 운동");
            assertThat(feed.getTotalVolume()).isEqualByComparingTo(new BigDecimal("600.00"));
        }
    }
}
