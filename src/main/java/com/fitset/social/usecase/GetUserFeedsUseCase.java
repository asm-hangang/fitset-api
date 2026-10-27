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
import com.fitset.social.service.SocialUserService;
import com.fitset.social.usecase.output.FeedSummaryOutput;
import com.fitset.user.domain.UserProfile;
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
public class GetUserFeedsUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final SocialUserService socialUserService;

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
        UserProfile author = socialUserService.getReachableProfile(input.loginUserId(), input.userId());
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
