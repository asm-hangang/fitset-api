package com.fitset.core.social.service;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.social.domain.Feeds;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.Workouts;
import com.fitset.core.training.service.WorkoutService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedCardQueryService {
    private final FeedService feedService;
    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;

    @Transactional(readOnly = true)
    public FeedCards buildFeedCards(List<UUID> feedIds) {
        List<Feed> feeds = feedService.getFeedsByIds(feedIds);
        List<Workout> workouts = workoutService.getWorkoutsByIds(new Feeds(feeds).workoutIds());
        Set<UUID> exerciseIds = new Workouts(workouts).exerciseIds();
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return FeedCards.of(feeds, workouts, exerciseMuscles, muscles);
    }
}
