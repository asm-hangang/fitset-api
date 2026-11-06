package com.fitset.domain.training.workout.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.CreateWorkoutRequest;
import com.fitset.api.dto.CreateWorkoutResponse;
import com.fitset.api.dto.UpdateWorkoutRequest;
import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.api.dto.WorkoutListResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedFanOutOutbox;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.service.FeedReactionCountReader;
import com.fitset.domain.social.feed.service.FeedWriter;
import com.fitset.domain.social.member.UserReachabilityReader;
import com.fitset.domain.training.routine.Routine;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.domain.WorkoutExerciseSet;
import com.fitset.domain.training.workout.domain.WorkoutHeartRate;
import com.fitset.domain.training.workout.domain.WorkoutMonth;
import com.fitset.domain.training.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutQueryDslRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final UserReachabilityReader userReachabilityReader;
    private final FeedReactionCountReader feedReactionCountReader;
    private final FeedWriter feedWriter;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery
    ) {
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(
                loginUserId, monthOf(yearMonth), routineId, updatedSince, pageQuery);
        List<Routine> routines = routineRepository.findAllByIdIn(linkedRoutineIdsOf(workouts));

        return WorkoutListResponse.of(workouts, routines);
    }

    @Transactional(readOnly = true)
    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        verifyReadable(workout, feed, loginUserId);

        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightAt(workout);
        WorkoutHeartRate heartRate = heartRateVisibleTo(workoutId, feed, loginUserId);
        List<WorkoutExerciseSet> personalRecords = personalRecordsOf(workout.getUserId(), workout.exerciseIds());

        WorkoutDetailResponse.FeedResponse feedResponse = feedOf(feed, workout, loginUserId);

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecords,
                bodyWeight,
                heartRate,
                feedResponse,
                weightHiddenFrom(feed, loginUserId),
                loginUserId);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        return workoutRepository.findByUserIdAndClientId(loginUserId, request.clientId())
                .map(this::toResponseOfCreated)
                .orElseGet(() -> create(loginUserId, request));
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(request.exerciseIds());

        Workout replacement = request.toWorkout(workout.getUserId(), workout.getClientId(), exercises);

        workout.replaceWith(replacement);
        feedRepository.findByWorkoutId(workoutId)
                .ifPresent(feed -> eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId())));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(workoutId);
        feedRepository.findByWorkoutId(workoutId).ifPresent(feedWriter::delete);
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    private @Nullable WorkoutMonth monthOf(@Nullable YearMonth yearMonth) {
        return yearMonth == null ? null : WorkoutMonth.of(yearMonth);
    }

    private List<UUID> linkedRoutineIdsOf(Slice<Workout> workouts) {
        return workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
    }

    private void verifyReadable(Workout workout, @Nullable Feed feed, UUID loginUserId) {
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return;
        }
        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
    }

    private @Nullable BigDecimal bodyWeightAt(Workout workout) {
        return bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
    }

    private @Nullable WorkoutHeartRate heartRateVisibleTo(UUID workoutId, @Nullable Feed feed, UUID loginUserId) {
        if (feed != null && feed.isHeartRateHiddenFrom(loginUserId)) {
            return null;
        }

        return workoutHeartRateRepository.findByWorkoutId(workoutId).orElse(null);
    }

    private List<WorkoutExerciseSet> personalRecordsOf(UUID userId, Set<UUID> exerciseIds) {
        return exerciseIds.stream()
                .map(exerciseId -> workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                userId, exerciseId))
                .flatMap(Optional::stream)
                .toList();
    }

    private WorkoutDetailResponse.@Nullable FeedResponse feedOf(
            @Nullable Feed feed,
            Workout workout,
            UUID loginUserId
    ) {
        if (feed == null) {
            return null;
        }
        List<UUID> unreachableUserIds = userReachabilityReader.readUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIdsOf(feed, comments));
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = feedReactionCountReader.read(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(feed, workout, exerciseMuscles, muscles, comments, participants,
                likeCount, likedByMe, commentLikeCounts, likedCommentIds);
    }

    private Set<UUID> participantIdsOf(Feed feed, List<FeedComment> comments) {
        return Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
    }

    private boolean weightHiddenFrom(@Nullable Feed feed, UUID loginUserId) {
        return feed != null && feed.isWeightHiddenFrom(loginUserId);
    }

    private CreateWorkoutResponse toResponseOfCreated(Workout created) {
        created.verifyNotDeleted();
        return CreateWorkoutResponse.from(created);
    }

    private CreateWorkoutResponse create(UUID loginUserId, CreateWorkoutRequest request) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(request.exerciseIds());

        Workout newWorkout = request.toWorkout(loginUserId, exercises);
        Workout workout = workoutRepository.save(newWorkout);

        request.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);
        Feed feed = feedRepository.save(request.toFeed(workout));
        feedFanOutOutboxRepository.save(new FeedFanOutOutbox(feed.getId()));
        eventPublisher.publishEvent(new FeedCreatedEvent(feed.getId()));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));

        return CreateWorkoutResponse.from(workout);
    }

    private void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null) {
            routineRepository.verifyExistsByIdAndDeletedAtIsNull(routineId);
        }
    }
}
