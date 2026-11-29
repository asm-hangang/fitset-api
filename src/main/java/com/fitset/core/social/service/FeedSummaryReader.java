package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedSummaryReader {

    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public FeedSummary read(Feed feed) {
        return readAll(List.of(feed)).getFirst();
    }

    public List<FeedSummary> readAll(List<Feed> feeds) {
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return FeedSummary.listOf(feeds, workouts, exerciseMuscles, muscles);
    }
}
