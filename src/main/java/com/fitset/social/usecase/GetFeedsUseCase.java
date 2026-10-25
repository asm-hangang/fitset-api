package com.fitset.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.social.usecase.output.FeedSummaryOutput;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetFeedsUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId,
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
        List<UUID> authorIds = Stream.concat(
                Stream.of(input.loginUserId()),
                followRepository.findFolloweeIdsByFollowerId(input.loginUserId()).stream()).toList();
        Slice<UUID> feedIds = feedRepository.findTimelineIdPage(
                input.loginUserId(), authorIds, FeedVisibility.PRIVATE, PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<Feed> feeds = feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds.getContent());
        List<Workout> workouts = workoutRepository.findAllByIdIn(feeds.stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new Output(
                FeedSummaryOutput.ofAll(
                        input.loginUserId(),
                        feeds,
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds),
                        userProfileRepository.findAllByUserIdIn(
                                feeds.stream().map(Feed::getUserId).collect(toUnmodifiableSet())),
                        feedLikeRepository.countAllByFeedIdIn(feedIds.getContent()),
                        feedCommentRepository.countAllByFeedIdIn(feedIds.getContent()),
                        feedLikeRepository.findFeedIdsLikedBy(input.loginUserId(), feedIds.getContent())),
                feedIds.hasNext());
    }
}
