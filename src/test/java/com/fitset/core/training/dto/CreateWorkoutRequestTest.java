package com.fitset.core.training.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.training.domain.WorkoutHeartRate;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.WorkoutFixture;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 값 범위·개수는 도메인 규칙이라 WorkoutTest·WorkoutHeartRateTest 가 덮는다.
 */
@DisplayName("운동 기록 생성 요청")
class CreateWorkoutRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");

    private static CreateWorkoutRequest request(List<CreateWorkoutRequest.ExerciseRequest> exercises) {
        return request(exercises, feed(null, FeedVisibility.PUBLIC, false));
    }

    private static CreateWorkoutRequest request(
            List<CreateWorkoutRequest.ExerciseRequest> exercises, CreateWorkoutRequest.FeedRequest feed) {
        return new CreateWorkoutRequest(UUID.randomUUID(), null, STARTED, ENDED, 3600, exercises, null, feed);
    }

    private static CreateWorkoutRequest requestWithHeartRate(CreateWorkoutRequest.HeartRateRequest heartRate) {
        return new CreateWorkoutRequest(
                UUID.randomUUID(),
                null,
                STARTED,
                ENDED,
                3600,
                List.of(exercise(List.of(defaultSet()))),
                heartRate,
                feed(null, FeedVisibility.PUBLIC, false));
    }

    private static CreateWorkoutRequest.HeartRateRequest heartRate(
            Integer averageBpm, Integer maxBpm, List<CreateWorkoutRequest.BarRequest> bars, List<Integer> zoneSeconds) {
        return new CreateWorkoutRequest.HeartRateRequest(averageBpm, maxBpm, bars, zoneSeconds);
    }

    private static List<CreateWorkoutRequest.BarRequest> barsOf(int count) {
        return Collections.nCopies(count, new CreateWorkoutRequest.BarRequest(120, 150));
    }

    private static CreateWorkoutRequest.FeedRequest feed(
            String content, FeedVisibility visibility, Boolean hideWeight) {
        return feed(content, visibility, hideWeight, null);
    }

    private static CreateWorkoutRequest.FeedRequest feed(
            String content, FeedVisibility visibility, Boolean hideWeight, Boolean hideHeartRate) {
        return new CreateWorkoutRequest.FeedRequest(content, visibility, hideWeight, hideHeartRate);
    }

    private static CreateWorkoutRequest.ExerciseRequest exercise(List<CreateWorkoutRequest.SetRequest> sets) {
        return new CreateWorkoutRequest.ExerciseRequest(UUID.randomUUID(), sets);
    }

    private static CreateWorkoutRequest.SetRequest set(String weight, Integer reps, Integer duration, Integer rest) {
        return new CreateWorkoutRequest.SetRequest(
                weight == null ? null : new BigDecimal(weight), reps, duration, rest);
    }

    private static CreateWorkoutRequest.SetRequest defaultSet() {
        return set("60.00", 10, 45, 90);
    }

    @Nested
    @DisplayName("종목을 검증할 때")
    class Exercises {

        @Test
        @DisplayName("종목이 비면 거른다")
        void rejectsEmptyExercises() {
            assertThat(VALIDATOR.validate(request(List.of()))).isNotEmpty();
        }

        @Test
        @DisplayName("한 개면 통과한다")
        void passesWithOneExercise() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of(defaultSet()))))))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("세트를 검증할 때")
    class Sets {

        @Test
        @DisplayName("세트가 비면 거른다")
        void rejectsEmptySets() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of())))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("종목 ID 가 없으면 거른다")
        void rejectsMissingExerciseId() {
            assertThat(VALIDATOR.validate(
                            request(List.of(new CreateWorkoutRequest.ExerciseRequest(null, List.of(defaultSet()))))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("세트 값이 없으면 통과한다")
        void passesWithEmptySetValues() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of(set(null, null, null, null)))))))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("피드 공개 범위를 검증할 때")
    class FeedSharing {

        @Test
        @DisplayName("피드가 없으면 거른다")
        void rejectsMissingFeed() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of(defaultSet()))), null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("공개 범위가 없으면 거른다")
        void rejectsMissingVisibility() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of(defaultSet()))), feed(null, null, false))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("한마디와 무게 숨기기는 비워도 통과한다")
        void passesWithoutContentAndHideWeight() {
            assertThat(VALIDATOR.validate(request(
                            List.of(exercise(List.of(defaultSet()))), feed(null, FeedVisibility.PRIVATE, null))))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("심박 요약을 검증할 때")
    class HeartRate {

        private static final List<Integer> ZONE_SECONDS = List.of(0, 600, 1800, 900, 300);

        @Test
        @DisplayName("없으면 통과한다")
        void passesWhenAbsent() {
            assertThat(VALIDATOR.validate(requestWithHeartRate(null))).isEmpty();
        }

        @Test
        @DisplayName("막대 40개 구간 5개면 통과한다")
        void passesWith40BarsAnd5Zones() {
            assertThat(VALIDATOR.validate(requestWithHeartRate(heartRate(135, 190, barsOf(40), ZONE_SECONDS))))
                    .isEmpty();
        }

        @Test
        @DisplayName("잰 값이 없는 막대 칸은 비워도 통과한다")
        void passesWithNullBar() {
            List<CreateWorkoutRequest.BarRequest> bars = new ArrayList<>(barsOf(40));
            bars.set(0, null);

            assertThat(VALIDATOR.validate(requestWithHeartRate(heartRate(135, 190, bars, ZONE_SECONDS))))
                    .isEmpty();
        }

        @Test
        @DisplayName("막대 칸의 최저 최고가 비면 거른다")
        void rejectsBarWithMissingMinMax() {
            List<CreateWorkoutRequest.BarRequest> bars = new ArrayList<>(barsOf(40));
            bars.set(0, new CreateWorkoutRequest.BarRequest(null, 150));

            assertThat(VALIDATOR.validate(requestWithHeartRate(heartRate(135, 190, bars, ZONE_SECONDS))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("구간 시간이 비면 거른다")
        void rejectsMissingZoneSeconds() {
            assertThat(VALIDATOR.validate(requestWithHeartRate(
                            heartRate(135, 190, barsOf(40), Arrays.asList(0, 600, null, 900, 300)))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("평균 최대 심박이 없으면 거른다")
        void rejectsMissingAverageOrMaxBpm() {
            assertThat(VALIDATOR.validate(requestWithHeartRate(heartRate(null, 190, barsOf(40), ZONE_SECONDS))))
                    .isNotEmpty();
            assertThat(VALIDATOR.validate(requestWithHeartRate(heartRate(135, null, barsOf(40), ZONE_SECONDS))))
                    .isNotEmpty();
        }
    }

    @Nested
    @DisplayName("심박 요약으로 옮길 때")
    class ToHeartRate {

        @Test
        @DisplayName("보낸 값을 그대로 담는다")
        void keepsSentValues() {
            // given
            List<CreateWorkoutRequest.BarRequest> bars = new ArrayList<>(barsOf(40));
            bars.set(39, null);
            UUID userId = UUID.randomUUID();
            CreateWorkoutRequest request =
                    requestWithHeartRate(heartRate(135, 190, bars, List.of(0, 600, 1800, 900, 300)));

            // when
            WorkoutHeartRate heartRate =
                    WorkoutFixture.toWorkout(userId, request).heartRate();

            // then
            assertThat(heartRate.getUserId()).isEqualTo(userId);
            assertThat(heartRate.getAverageBpm()).isEqualTo(135);
            assertThat(heartRate.getMaxBpm()).isEqualTo(190);
            assertThat(heartRate.getBars()).hasSize(40);
            assertThat(heartRate.getBars().getLast()).isNull();
            assertThat(heartRate.getZoneSeconds()).containsExactly(0, 600, 1800, 900, 300);
        }

        @Test
        @DisplayName("워치 없이 한 운동이면 비어 있다")
        void emptyWhenNoWatch() {
            CreateWorkoutRequest request = requestWithHeartRate(null);

            assertThat(WorkoutFixture.toWorkout(UUID.randomUUID(), request).heartRate())
                    .isNull();
        }
    }

    @Nested
    @DisplayName("피드로 옮길 때")
    class ToFeed {

        @Test
        @DisplayName("한마디 공개 범위 무게 숨기기를 담는다")
        void keepsContentVisibilityAndHideWeight() {
            // given
            UUID userId = UUID.randomUUID();
            CreateWorkoutRequest request =
                    request(List.of(exercise(List.of(defaultSet()))), feed("오운완", FeedVisibility.PRIVATE, true));

            // when
            Feed feed =
                    Feed.of(WorkoutFixture.toWorkout(userId, request), FeedFixture.BENCH_FEED_TITLE, request.toShare());

            // then
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
        }

        @Test
        @DisplayName("무게 숨기기를 비우면 보인다")
        void showsWeightWhenHideWeightOmitted() {
            CreateWorkoutRequest request =
                    request(List.of(exercise(List.of(defaultSet()))), feed(null, FeedVisibility.PUBLIC, null));

            assertThat(Feed.of(
                                    WorkoutFixture.toWorkout(UUID.randomUUID(), request),
                                    FeedFixture.BENCH_FEED_TITLE,
                                    request.toShare())
                            .getSharing()
                            .isHideWeight())
                    .isFalse();
        }

        @Test
        @DisplayName("심박 숨기기를 비우면 숨긴다")
        void hidesHeartRateWhenHideHeartRateOmitted() {
            CreateWorkoutRequest request =
                    request(List.of(exercise(List.of(defaultSet()))), feed(null, FeedVisibility.PUBLIC, null, null));

            assertThat(Feed.of(
                                    WorkoutFixture.toWorkout(UUID.randomUUID(), request),
                                    FeedFixture.BENCH_FEED_TITLE,
                                    request.toShare())
                            .getSharing()
                            .isHideHeartRate())
                    .isTrue();
        }

        @Test
        @DisplayName("심박 숨기기를 끄면 보인다")
        void showsHeartRateWhenHideHeartRateOff() {
            CreateWorkoutRequest request =
                    request(List.of(exercise(List.of(defaultSet()))), feed(null, FeedVisibility.PUBLIC, null, false));

            assertThat(Feed.of(
                                    WorkoutFixture.toWorkout(UUID.randomUUID(), request),
                                    FeedFixture.BENCH_FEED_TITLE,
                                    request.toShare())
                            .getSharing()
                            .isHideHeartRate())
                    .isFalse();
        }
    }
}
