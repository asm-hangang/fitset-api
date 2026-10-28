package com.fitset.api.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.feed.mapper.GetUserFeedsMapper;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedCount;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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
            List<Feed> items,
            boolean hasNext
    ) {

        public record Feed(
                UUID id,
                UUID workoutId,
                Author author,
                String title,
                String content,
                FeedVisibility visibility,
                Instant startedAt,
                int activeDuration,
                int exerciseCount,
                int setCount,
                boolean hideWeight,
                boolean hideHeartRate,
                BigDecimal totalVolume,
                BigDecimal maxWeight,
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

    public Output execute(Input input) {
        UserProfile author = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        boolean mine = input.userId().equals(input.loginUserId());
        List<FeedVisibility> visibilities = FeedVisibility.visibleTo(mine);
        Slice<Feed> feeds = feedRepository.findPageByUserId(input.userId(), visibilities, pageRequest);
        List<UUID> feedIds = feeds.getContent().stream().map(Feed::getId).toList();
        List<UUID> workoutIds = feeds.getContent().stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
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
}
