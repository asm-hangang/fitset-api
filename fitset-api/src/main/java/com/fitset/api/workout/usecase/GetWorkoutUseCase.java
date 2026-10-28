package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.usecase.mapper.GetWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.social.CommentLikeCount;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;

    public record Input(
            UUID loginUserId,
            UUID workoutId
    ) {
    }

    public record Output(
            UUID id,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int pause,
            int activeDuration,
            Integer calories,
            List<Exercise> exercises,
            HeartRate heartRate,
            Feed feed
    ) {

        public record Exercise(
                UUID id,
                UUID exerciseId,
                String exerciseName,
                ExerciseType exerciseType,
                int sortOrder,
                List<Set> sets
        ) {

            public record Set(
                    UUID id,
                    int sortOrder,
                    BigDecimal weight,
                    Integer reps,
                    Integer duration,
                    int rest,
                    BigDecimal oneRepMax,
                    boolean personalRecord
            ) {
            }
        }

        public record HeartRate(
                int averageBpm,
                Integer maxBpm,
                List<HeartRateBar> bars,
                List<Integer> zoneSeconds
        ) {
        }

        public record Feed(
                UUID id,
                Author author,
                String title,
                String content,
                FeedVisibility visibility,
                boolean hideWeight,
                boolean hideHeartRate,
                List<Muscle> primaryMuscles,
                List<Muscle> secondaryMuscles,
                long likeCount,
                boolean likedByMe,
                List<Comment> comments,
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

            public record Comment(
                    UUID id,
                    Author author,
                    String content,
                    long likeCount,
                    boolean likedByMe,
                    Instant createdAt
            ) {
            }
        }
    }

    public Output execute(Input input) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(input.workoutId());
        Feed feed = feedRepository.findByWorkoutId(input.workoutId()).orElse(null);
        if (feed == null) {
            workout.verifyOwner(input.loginUserId());
        } else {
            boolean blocked = blockRepository.existsBetween(input.loginUserId(), workout.getUserId());
            feed.verifyVisibleTo(input.loginUserId(), blocked);
        }
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
        WorkoutHeartRate heartRate = feed != null && feed.isHeartRateHiddenFrom(input.loginUserId())
                ? null
                : workoutHeartRateRepository.findByWorkoutId(input.workoutId()).orElse(null);
        List<WorkoutExerciseSet> personalRecords = workoutQueryDslRepository.findBestSets(workout.getUserId(), exercises);
        Output.Feed feedOutput = null;
        if (feed != null) {
            List<FeedComment> comments = feedCommentRepository.findAllVisibleTo(feed.getId(), input.loginUserId());
            Set<UUID> participantIds = Stream.concat(
                            Stream.of(feed.getUserId()),
                            comments.stream().map(FeedComment::getUserId))
                    .collect(toUnmodifiableSet());
            List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
            List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
            List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
            long likeCount = feedLikeRepository.countByFeedId(feed.getId());
            boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), input.loginUserId());
            List<CommentLikeCount> commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
            List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), input.loginUserId());
            feedOutput = GetWorkoutMapper.toFeed(feed, workout, exerciseMuscles, muscles, comments, participants,
                    likeCount, likedByMe, commentLikeCounts, likedCommentIds);
        }
        boolean weightHidden = feed != null && feed.isWeightHiddenFrom(input.loginUserId());
        boolean owner = workout.getUserId().equals(input.loginUserId());

        return GetWorkoutMapper.toOutput(
                workout,
                exercises,
                personalRecords,
                bodyWeight,
                heartRate,
                feedOutput,
                weightHidden,
                owner);
    }
}
