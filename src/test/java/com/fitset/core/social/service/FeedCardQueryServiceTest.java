package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 카드 조립")
class FeedCardQueryServiceTest {
    @Mock
    FeedService feedService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    FeedCardQueryService query;

    @Test
    @DisplayName("운동과 종목을 함께 조회해 주동근을 붙인다")
    void attachesPrimaryMuscles() {
        UUID viewer = UUID.randomUUID();
        Workout workout = FeedFixture.benchWorkout(viewer);
        Feed feed = FeedFixture.benchFeed(workout);
        UUID exerciseId = workout.exerciseIds().iterator().next();
        UUID chestId = UUID.randomUUID();
        given(feedService.getFeedsByIds(List.of(feed.getId()))).willReturn(List.of(feed));
        given(workoutService.getWorkoutsByIds(List.of(workout.getId()))).willReturn(List.of(workout));
        given(exerciseService.getExerciseMusclesByExerciseIds(Set.of(exerciseId)))
                .willReturn(ExerciseMuscles.from(
                        List.of(ExerciseFixture.withMuscles(exerciseId, List.of(chestId), List.of()))));
        given(exerciseService.getMusclesByExerciseIds(Set.of(exerciseId)))
                .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));

        FeedCards cards = query.buildFeedCards(List.of(feed.getId()));
        FeedCard card = cards.values().getFirst();
        assertThat(card.feedId()).isEqualTo(feed.getId());
        assertThat(card.workout().primaryMuscles())
                .extracting(muscle -> muscle.muscleId())
                .containsExactly(chestId);
    }
}
