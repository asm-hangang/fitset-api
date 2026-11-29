package com.fitset.core.social.service;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.repository.FeedCardRedisRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedCardReader {

    private final FeedCardRedisRepository feedCardRedisRepository;
    private final FeedRepository feedRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public List<FeedCard> readAll(List<UUID> feedIds) {
        List<FeedCard> cachedCards = feedCardRedisRepository.findAllByFeedIdIn(feedIds);
        Set<UUID> cachedFeedIds = cachedCards.stream().map(FeedCard::feedId).collect(toUnmodifiableSet());
        List<UUID> missingFeedIds = feedIds.stream()
                .filter(feedId -> !cachedFeedIds.contains(feedId))
                .toList();
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        List<FeedCard> builtCards = buildFeedCards(missingFeedIds);
        feedCardRedisRepository.saveAllIfAbsent(builtCards);

        Map<UUID, FeedCard> cardById =
                Stream.concat(cachedCards.stream(), builtCards.stream()).collect(toMap(FeedCard::feedId, identity()));

        return feedIds.stream().map(cardById::get).filter(Objects::nonNull).toList();
    }

    public void invalidateAll(Collection<UUID> feedIds) {
        feedCardRedisRepository.invalidateAll(feedIds);
    }

    private List<FeedCard> buildFeedCards(List<UUID> feedIds) {
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        Map<UUID, Workout> workoutById =
                workoutRepository.findAllByIdIn(workoutIds).stream().collect(toMap(Workout::getId, identity()));

        Set<UUID> exerciseIds = workoutById.values().stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return feeds.stream()
                .map(feed -> FeedCard.of(
                        feed, requireNonNull(workoutById.get(feed.getWorkoutId())), exerciseMuscles, muscles))
                .toList();
    }
}
