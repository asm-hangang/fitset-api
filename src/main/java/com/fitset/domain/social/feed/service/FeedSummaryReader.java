package com.fitset.domain.social.feed.service;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedSummary;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedSummaryReader {

    private final FeedRepository feedRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public List<FeedSummary> read(List<UUID> feedIds) {
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);

        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        Map<UUID, Workout> workoutById = workoutRepository.findAllByIdIn(workoutIds).stream()
                .collect(toMap(Workout::getId, identity()));

        Set<UUID> exerciseIds = workoutById.values().stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return feeds.stream()
                .map(feed -> new FeedSummary(
                        feed.getId(),
                        feed.getUserId(),
                        feed.getWorkoutId(),
                        requireNonNull(workoutById.get(feed.getWorkoutId())).title(exerciseMuscles, muscles),
                        feed.getContent()))
                .toList();
    }

    public Optional<FeedSummary> find(UUID feedId) {
        return read(List.of(feedId)).stream().findFirst();
    }

    public FeedSummary get(UUID feedId) {
        return find(feedId).orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }
}
