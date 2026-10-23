package com.fitset.workout.service;

import static com.fitset.exercise.domain.QExercise.exercise;
import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workout.domain.QWorkoutExercise.workoutExercise;
import static com.fitset.workout.domain.QWorkoutExerciseSet.workoutExerciseSet;
import static com.fitset.workouttemplate.domain.QWorkoutTemplate.workoutTemplate;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.WorkoutHeartRate;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutDetailResponse.InnerFeedResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutQueryService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final JPAQueryFactory queryFactory;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;

    public PaginationResponse<WorkoutSummaryResponse> getWorkouts(
            UUID loginUserId,
            YearMonth month,
            UUID routineId,
            Instant updatedSince,
            int page,
            int limit
    ) {
        BooleanExpression changedSince = updatedSince == null
                ? workout.deletedAt.isNull()
                : workout.updatedAt.gt(updatedSince);
        BooleanExpression ofRoutine = routineId == null ? null : workout.workoutTemplateId.eq(routineId);
        BooleanExpression startedInMonth = month == null ? null
                : workout.startedAt.goe(month.atDay(1).atStartOfDay(KST).toInstant())
                        .and(workout.startedAt.lt(month.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant()));
        PageQuery query = PageQuery.of(page, limit);
        List<WorkoutSummaryResponse> rows = queryFactory
                .select(Projections.constructor(WorkoutSummaryResponse.class,
                        workout.id, workoutTemplate.name, workout.startedAt, workout.endedAt,
                        workout.activeDuration,
                        workoutExercise.countDistinct().intValue(),
                        workoutExerciseSet.weight.multiply(workoutExerciseSet.reps).sumBigDecimal()
                                .coalesce(BigDecimal.ZERO),
                        workout.updatedAt, workout.deletedAt))
                .from(workout)
                .leftJoin(workout.exercises, workoutExercise)
                .leftJoin(workoutExercise.sets, workoutExerciseSet)
                .leftJoin(workoutTemplate).on(workoutTemplate.id.eq(workout.workoutTemplateId))
                .where(workout.userId.eq(loginUserId), changedSince, startedInMonth, ofRoutine)
                .groupBy(workout.id, workoutTemplate.name, workout.startedAt, workout.endedAt, workout.activeDuration,
                        workout.updatedAt, workout.deletedAt)
                .orderBy(updatedSince == null
                        ? new OrderSpecifier[] {workout.startedAt.desc(), workout.id.desc()}
                        : new OrderSpecifier[] {workout.updatedAt.asc(), workout.id.asc()})
                .offset(query.offset())
                .limit(query.limit() + 1L)
                .fetch();

        return new PaginationResponse<>(
                rows.stream().limit(query.limit()).toList(),
                rows.size() > query.limit());
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout found = queryFactory
                .selectFrom(workout)
                .where(workout.id.eq(workoutId), workout.deletedAt.isNull())
                .fetchOne();
        if (found == null) {
            throw new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND);
        }
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            found.verifyOwner(loginUserId);
        } else {
            feed.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, found.getUserId()));
        }
        List<Exercise> exercises = queryFactory
                .selectFrom(exercise)
                .where(exercise.id.in(found.exerciseIds()))
                .fetch();

        BigDecimal bodyWeight = bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(found.getUserId(), found.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(found.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
        WorkoutHeartRate heartRate = feed != null && feed.isHeartRateHiddenFrom(loginUserId)
                ? null
                : workoutHeartRateRepository.findByWorkoutId(workoutId).orElse(null);

        return WorkoutDetailResponse.of(
                found,
                exercises,
                findBestSets(found.getUserId(), exercises),
                bodyWeight,
                heartRate,
                feed == null ? null : feedOf(loginUserId, feed, found),
                feed != null && feed.isWeightHiddenFrom(loginUserId),
                found.getUserId().equals(loginUserId));
    }

    private InnerFeedResponse feedOf(UUID loginUserId, Feed feed, Workout found) {
        List<FeedComment> comments = feedCommentRepository.findAllVisibleTo(feed.getId(), loginUserId);

        return InnerFeedResponse.of(
                feed,
                found,
                exerciseMuscleRepository.findByExerciseIdIn(found.exerciseIds()),
                muscleRepository.findAllByExerciseIdIn(found.exerciseIds()),
                comments,
                userProfileRepository.findAllByUserIdIn(
                        Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                                .collect(toUnmodifiableSet())),
                feedLikeRepository.countByFeedId(feed.getId()),
                feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId),
                feedCommentLikeRepository.countAllByFeedId(feed.getId()),
                feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId));
    }

    private List<WorkoutExerciseSet> findBestSets(UUID userId, Collection<Exercise> exercises) {
        List<WorkoutExerciseSet> bestSets = new ArrayList<>();
        for (Exercise target : exercises) {
            BooleanExpression recorded = switch (target.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.gt(BigDecimal.ZERO);
                case REPS_ONLY -> workoutExerciseSet.reps.gt(0);
                case DURATION -> workoutExerciseSet.duration.gt(0);
            };
            OrderSpecifier<?> bestFirst = switch (target.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.desc();
                case REPS_ONLY -> workoutExerciseSet.reps.desc();
                case DURATION -> workoutExerciseSet.duration.desc();
            };
            WorkoutExerciseSet best = queryFactory
                    .selectFrom(workoutExerciseSet)
                    .join(workoutExerciseSet.workoutExercise, workoutExercise)
                    .join(workoutExercise.workout, workout)
                    .where(workoutExerciseSet.userId.eq(userId),
                            workoutExerciseSet.exerciseId.eq(target.getId()),
                            workout.deletedAt.isNull(),
                            recorded)
                    .orderBy(bestFirst, workoutExerciseSet.createdAt.asc(), workoutExerciseSet.id.asc())
                    .fetchFirst();
            if (best != null) {
                bestSets.add(best);
            }
        }

        return bestSets;
    }
}
