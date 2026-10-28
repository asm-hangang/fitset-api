package com.fitset.api.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.service.UserReachabilityService;
import com.fitset.api.social.usecase.output.FeedSummaryOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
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
public class GetUserFeedsUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
            UUID userId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<FeedSummaryOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        UserProfile author = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());
        Slice<Feed> feeds = feedRepository.findPageByUserId(
                input.userId(),
                FeedVisibility.visibleTo(input.userId().equals(input.loginUserId())),
                PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> feedIds = feeds.getContent().stream().map(Feed::getId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(
                feeds.getContent().stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new Output(
                FeedSummaryOutput.ofAll(
                        input.loginUserId(),
                        feeds.getContent(),
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds),
                        List.of(author),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(input.loginUserId(), feedIds)),
                feeds.hasNext());
    }
}
