package com.fitset.workout.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutHeartRate;
import com.fitset.workout.usecase.CreateWorkoutUseCase;
import com.fitset.workout.usecase.CreateWorkoutUseCase.ExerciseInput;
import com.fitset.workout.usecase.CreateWorkoutUseCase.FeedInput;
import com.fitset.workout.usecase.CreateWorkoutUseCase.HeartRateInput;
import com.fitset.workout.usecase.CreateWorkoutUseCase.SetInput;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 값 범위·개수는 도메인 규칙이라 WorkoutTest·WorkoutHeartRateTest 가 덮는다.
 */
class CreateWorkoutRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");

    private static CreateWorkoutRequest 요청(List<ExerciseInput> exercises) {
        return 요청(exercises, 피드(null, FeedVisibility.PUBLIC, false));
    }

    private static CreateWorkoutRequest 요청(List<ExerciseInput> exercises, FeedInput feed) {
        return new CreateWorkoutRequest(UUID.randomUUID(), null, STARTED, ENDED, 3600, exercises, null, feed);
    }

    private static CreateWorkoutRequest 심박_요청(HeartRateInput heartRate) {
        return new CreateWorkoutRequest(UUID.randomUUID(), null, STARTED, ENDED, 3600, List.of(종목(List.of(기본_세트()))),
                heartRate, 피드(null, FeedVisibility.PUBLIC, false));
    }

    private static HeartRateInput 심박(Integer averageBpm, Integer maxBpm, List<HeartRateBar> bars, List<Integer> zoneSeconds) {
        return new HeartRateInput(averageBpm, maxBpm, bars, zoneSeconds);
    }

    private static List<HeartRateBar> 막대(int count) {
        return Collections.nCopies(count, new HeartRateBar(120, 150));
    }

    private static FeedInput 피드(String content, FeedVisibility visibility, Boolean hideWeight) {
        return 피드(content, visibility, hideWeight, null);
    }

    private static FeedInput 피드(String content, FeedVisibility visibility, Boolean hideWeight, Boolean hideHeartRate) {
        return new FeedInput(content, visibility, hideWeight, hideHeartRate);
    }

    private static ExerciseInput 종목(List<SetInput> sets) {
        return new ExerciseInput(UUID.randomUUID(), sets);
    }

    private static SetInput 세트(String weight, Integer reps, Integer duration, Integer rest) {
        return new SetInput(weight == null ? null : new BigDecimal(weight), reps, duration, rest);
    }

    private static SetInput 기본_세트() {
        return 세트("60.00", 10, 45, 90);
    }

    @Nested
    class 운동_기록은_종목을_1개_이상_가진다 {

        @Test
        void 종목이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of()))).isNotEmpty();
        }

        @Test
        void 한_개면_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(기본_세트())))))).isEmpty();
        }
    }

    @Nested
    class 종목은_세트를_1개_이상_가진다 {

        @Test
        void 세트가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of()))))).isNotEmpty();
        }

        @Test
        void 종목_ID가_없으면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(new ExerciseInput(null, List.of(기본_세트())))))).isNotEmpty();
        }

        @Test
        void 세트_값이_없으면_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트(null, null, null, null))))))).isEmpty();
        }
    }

    @Nested
    class 운동_기록은_피드_공개_범위를_함께_받는다 {

        @Test
        void 피드가_없으면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(기본_세트()))), null))).isNotEmpty();
        }

        @Test
        void 공개_범위가_없으면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(기본_세트()))), 피드(null, null, false)))).isNotEmpty();
        }

        @Test
        void 한마디가_500자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(
                    요청(List.of(종목(List.of(기본_세트()))), 피드("가".repeat(501), FeedVisibility.PUBLIC, false))))
                    .isNotEmpty();
        }

        @Test
        void 한마디와_무게_숨기기는_비워도_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(기본_세트()))), 피드(null, FeedVisibility.PRIVATE, null))))
                    .isEmpty();
        }
    }

    @Nested
    class 심박_요약은_없어도_되고_있으면_칸이_비면_안_된다 {

        private static final List<Integer> 구간 = List.of(0, 600, 1800, 900, 300);

        @Test
        void 없으면_통과한다() {
            assertThat(VALIDATOR.validate(심박_요청(null))).isEmpty();
        }

        @Test
        void 막대_40개_구간_5개면_통과한다() {
            assertThat(VALIDATOR.validate(심박_요청(심박(135, 190, 막대(40), 구간)))).isEmpty();
        }

        @Test
        void 잰_값이_없는_막대_칸은_비워도_통과한다() {
            List<HeartRateBar> bars = new ArrayList<>(막대(40));
            bars.set(0, null);

            assertThat(VALIDATOR.validate(심박_요청(심박(135, 190, bars, 구간)))).isEmpty();
        }

        @Test
        void 막대_칸_안의_최저_최고가_비면_거른다() {
            List<HeartRateBar> bars = new ArrayList<>(막대(40));
            bars.set(0, new HeartRateBar(null, 150));

            assertThat(VALIDATOR.validate(심박_요청(심박(135, 190, bars, 구간)))).isNotEmpty();
        }

        @Test
        void 구간_시간이_비면_거른다() {
            assertThat(VALIDATOR.validate(심박_요청(심박(135, 190, 막대(40), Arrays.asList(0, 600, null, 900, 300)))))
                    .isNotEmpty();
        }

        @Test
        void 평균_최대_심박이_없으면_거른다() {
            assertThat(VALIDATOR.validate(심박_요청(심박(null, 190, 막대(40), 구간)))).isNotEmpty();
            assertThat(VALIDATOR.validate(심박_요청(심박(135, null, 막대(40), 구간)))).isNotEmpty();
        }
    }

    @Nested
    class 심박_요약은_기록에_붙어_저장된다 {

        @Test
        void 보낸_값을_그대로_담는다() {
            // given
            List<HeartRateBar> bars = new ArrayList<>(막대(40));
            bars.set(39, null);
            UUID userId = UUID.randomUUID();
            CreateWorkoutUseCase.Input input =
                    심박_요청(심박(135, 190, bars, List.of(0, 600, 1800, 900, 300))).toInput(userId);
            Workout workout = input.toWorkout();

            // when
            WorkoutHeartRate heartRate = input.toHeartRate(workout).orElseThrow();

            // then
            assertThat(heartRate.getUserId()).isEqualTo(userId);
            assertThat(heartRate.getAverageBpm()).isEqualTo(135);
            assertThat(heartRate.getMaxBpm()).isEqualTo(190);
            assertThat(heartRate.getBars()).hasSize(40);
            assertThat(heartRate.getBars().getLast()).isNull();
            assertThat(heartRate.getZoneSeconds()).containsExactly(0, 600, 1800, 900, 300);
        }

        @Test
        void 워치_없이_한_운동이면_비어_있다() {
            CreateWorkoutUseCase.Input input = 심박_요청(null).toInput(UUID.randomUUID());

            assertThat(input.toHeartRate(input.toWorkout())).isEmpty();
        }
    }

    @Nested
    class 피드는_고른_옵션을_그대로_담는다 {

        @Test
        void 한마디_공개_범위_무게_숨기기를_담는다() {
            // given
            UUID userId = UUID.randomUUID();
            CreateWorkoutUseCase.Input input =
                    요청(List.of(종목(List.of(기본_세트()))), 피드("오운완", FeedVisibility.PRIVATE, true)).toInput(userId);

            // when
            Feed feed = input.toFeed(input.toWorkout());

            // then
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.isHideWeight()).isTrue();
        }

        @Test
        void 무게_숨기기를_비우면_보인다() {
            CreateWorkoutUseCase.Input input =
                    요청(List.of(종목(List.of(기본_세트()))), 피드(null, FeedVisibility.PUBLIC, null)).toInput(UUID.randomUUID());

            assertThat(input.toFeed(input.toWorkout()).isHideWeight()).isFalse();
        }

        @Test
        void 심박_숨기기를_비우면_숨긴다() {
            CreateWorkoutUseCase.Input input =
                    요청(List.of(종목(List.of(기본_세트()))), 피드(null, FeedVisibility.PUBLIC, null, null)).toInput(UUID.randomUUID());

            assertThat(input.toFeed(input.toWorkout()).isHideHeartRate()).isTrue();
        }

        @Test
        void 심박_숨기기를_끄면_보인다() {
            CreateWorkoutUseCase.Input input =
                    요청(List.of(종목(List.of(기본_세트()))), 피드(null, FeedVisibility.PUBLIC, null, false)).toInput(UUID.randomUUID());

            assertThat(input.toFeed(input.toWorkout()).isHideHeartRate()).isFalse();
        }
    }
}
