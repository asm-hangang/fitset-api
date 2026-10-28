package com.fitset.api.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.usecase.mapper.GetFeedsMapper;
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
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(input.loginUserId());
        List<UUID> authorIds = Stream.concat(Stream.of(input.loginUserId()), followeeIds.stream()).toList();
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<UUID> feedIds = feedRepository.findTimelineIdPage(
                input.loginUserId(), authorIds, FeedVisibility.PRIVATE, pageRequest);
        List<Feed> feeds = feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds.getContent());
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        Set<UUID> feedAuthorIds = feeds.stream().map(Feed::getUserId).collect(toUnmodifiableSet());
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
}
