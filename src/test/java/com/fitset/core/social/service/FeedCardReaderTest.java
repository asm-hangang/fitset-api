package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.repository.FeedCardRedisRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 카드 리더")
class FeedCardReaderTest {

    @Mock
    FeedCardRedisRepository feedCardRedisRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @InjectMocks
    FeedCardReader feedCardReader;

    private final UUID author = UUID.randomUUID();

    @Nested
    @DisplayName("피드 카드를 읽을 때")
    class ReadAll {

        @Test
        @DisplayName("모두 캐시에 있으면 DB 를 읽지 않는다")
        void returnsCachedCardsWithoutDatabase() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            FeedCard cachedCard = FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
            given(feedCardRedisRepository.findAllByFeedIdIn(List.of(feed.getId())))
                    .willReturn(List.of(cachedCard));

            // when
            List<FeedCard> cards = feedCardReader.readAll(List.of(feed.getId()));

            // then
            assertThat(cards).containsExactly(cachedCard);
            verify(feedRepository, never()).findAllByIdIn(any());
            verify(feedCardRedisRepository, never()).saveAllIfAbsent(any());
        }

        @Test
        @DisplayName("캐시에 없는 카드만 DB 로 만들어 캐시에 채우고 요청한 순서를 지킨다")
        void buildsOnlyMissingCardsAndKeepsRequestedOrder() {
            // given
            Workout cachedWorkout = FeedFixture.benchWorkout(author);
            Feed cachedFeed = FeedFixture.benchFeed(cachedWorkout);
            FeedCard cachedCard = FeedCard.of(cachedFeed, cachedWorkout, new ExerciseMuscles(List.of()), List.of());
            Workout missingWorkout = FeedFixture.benchWorkout(author);
            Feed missingFeed = FeedFixture.benchFeed(missingWorkout);
            List<UUID> feedIds = List.of(missingFeed.getId(), cachedFeed.getId());
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(cachedCard));
            given(feedRepository.findAllByIdIn(List.of(missingFeed.getId()))).willReturn(List.of(missingFeed));
            given(workoutRepository.findAllByIdIn(List.of(missingWorkout.getId())))
                    .willReturn(List.of(missingWorkout));
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of()));

            // when
            List<FeedCard> cards = feedCardReader.readAll(feedIds);

            // then
            assertThat(cards).extracting(FeedCard::feedId).containsExactly(missingFeed.getId(), cachedFeed.getId());
            verify(feedCardRedisRepository).saveAllIfAbsent(List.of(cards.getFirst()));
        }

        @Test
        @DisplayName("기록의 제목·종목 수·세트 수·주동근을 카드에 담는다")
        void buildsCardWithWorkoutSummary() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            given(feedRepository.findAllByIdIn(List.of(feed.getId()))).willReturn(List.of(feed));
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(
                            new ExerciseMuscles(List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));

            // when
            FeedCard card = feedCardReader.readAll(List.of(feed.getId())).getFirst();

            // then
            assertThat(card.userId()).isEqualTo(author);
            assertThat(card.workout().workoutId()).isEqualTo(workout.getId());
            assertThat(card.workout().title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(card.workout().exerciseCount()).isEqualTo(1);
            assertThat(card.workout().setCount()).isEqualTo(2);
            assertThat(card.workout().primaryMuscles()).singleElement().satisfies(muscle -> {
                assertThat(muscle.muscleId()).isEqualTo(chestId);
                assertThat(muscle.activation()).isEqualTo(100);
            });
        }

        @Test
        @DisplayName("캐시에도 DB 에도 없는 피드는 건너뛴다")
        void skipsFeedMissingFromDatabase() {
            UUID deletedFeedId = UUID.randomUUID();
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of()));

            List<FeedCard> cards = feedCardReader.readAll(List.of(deletedFeedId));

            assertThat(cards).isEmpty();
        }
    }

    @Nested
    @DisplayName("피드 카드 캐시를 무효화할 때")
    class InvalidateAll {

        @Test
        @DisplayName("주어진 피드의 카드를 캐시에서 지운다")
        void invalidatesCards() {
            List<UUID> feedIds = List.of(UUID.randomUUID(), UUID.randomUUID());

            feedCardReader.invalidateAll(feedIds);

            verify(feedCardRedisRepository).invalidateAll(feedIds);
        }
    }
}
