package com.fitset.api.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.feed.mapper.GetUserFeedsMapper;
import com.fitset.api.social.member.service.UserReachabilityService;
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
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
        UserProfile author = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());

        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        boolean mine = input.userId().equals(input.loginUserId());
        List<FeedVisibility> visibilities = FeedVisibility.visibleTo(mine);
        Slice<Feed> feeds = feedRepository.findPageByUserId(input.userId(), visibilities, pageRequest);

        List<UUID> workoutIds = workoutIdsOf(feeds);
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UUID> feedIds = feedIdsOf(feeds);
        List<FeedCount> likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        List<FeedCount> commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(input.loginUserId(), feedIds);

        return GetUserFeedsMapper.toOutput(
                input.loginUserId(),
                feeds.getContent(),
                workouts,
                exerciseMuscles,
                muscles,
                List.of(author),
                likeCounts,
                commentCounts,
                likedFeedIds,
                feeds.hasNext());
    }

    private List<UUID> feedIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getId).toList();
    }

    private List<UUID> workoutIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getWorkoutId).toList();
    }

    private Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
