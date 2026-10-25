package com.fitset.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.usecase.output.AdminFeedOutput;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetLatestFeedsUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            int page,
            int limit
    ) {
    }

    public record Output(
            List<AdminFeedOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        Slice<Feed> feeds = feedRepository.findLatestPage(PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> feedIds = feeds.getContent().stream().map(Feed::getId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(
                feeds.getContent().stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new Output(
                AdminFeedOutput.ofAll(
                        feeds.getContent(),
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds),
                        userProfileRepository.findAllByUserIdIn(feeds.getContent().stream().map(Feed::getUserId).toList()),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds)),
                feeds.hasNext());
    }
}
