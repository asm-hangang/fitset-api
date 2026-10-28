package com.fitset.api.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.feed.mapper.GetFeedsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
            List<Feed> items,
            boolean hasNext
    ) {

        public record Feed(
                UUID id,
                UUID workoutId,
                Author author,
                String title,
                @Nullable String content,
                FeedVisibility visibility,
                Instant startedAt,
                int activeDuration,
                int exerciseCount,
                int setCount,
                boolean hideWeight,
                boolean hideHeartRate,
                @Nullable BigDecimal totalVolume,
                @Nullable BigDecimal maxWeight,
                List<Muscle> primaryMuscles,
                List<Muscle> secondaryMuscles,
                long likeCount,
                boolean likedByMe,
                long commentCount,
                Instant createdAt
        ) {

            public record Author(
                    UUID userId,
                    String nickname,
                    String profileImageUrl
            ) {
            }

            public record Muscle(
                    UUID muscleId,
                    String name,
                    int activation
            ) {
            }
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(input.loginUserId());
        List<UUID> authorIds = timelineAuthorIdsOf(input.loginUserId(), followeeIds);

        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        List<FeedVisibility> visibilities = FeedVisibility.visibleTo(false);
        Slice<UUID> feedIds = feedRepository.findTimelineIdPage(
                input.loginUserId(), authorIds, visibilities, pageRequest);
        List<Feed> feeds = feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds.getContent());

        List<UUID> workoutIds = workoutIdsOf(feeds);
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        Set<UUID> feedAuthorIds = authorIdsOf(feeds);
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(feedAuthorIds);

        List<FeedCount> likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds.getContent());
        List<FeedCount> commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds.getContent());
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(input.loginUserId(), feedIds.getContent());

        return GetFeedsMapper.toOutput(
                input.loginUserId(),
                feeds,
                workouts,
                exerciseMuscles,
                muscles,
                authors,
                likeCounts,
                commentCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    private List<UUID> timelineAuthorIdsOf(UUID loginUserId, List<UUID> followeeIds) {
        return Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
    }

    private List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private Set<UUID> authorIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getUserId).collect(toUnmodifiableSet());
    }
}
