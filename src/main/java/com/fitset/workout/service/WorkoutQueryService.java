package com.fitset.workout.service;

import static com.fitset.exercise.entity.QExerciseEntity.exerciseEntity;
import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workout.domain.QWorkoutExercise.workoutExercise;
import static com.fitset.workout.domain.QWorkoutExerciseSet.workoutExerciseSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.dto.ExerciseSetHistoryResponse;
import com.fitset.workout.dto.WorkoutCalendarDayResponse;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.DateTemplate;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutQueryService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final JPAQueryFactory queryFactory;

    public PaginationResponse<WorkoutSummaryResponse> getWorkouts(
            UUID loginUserId,
            YearMonth month,
            int page,
            int limit
    ) {
        BooleanExpression startedInMonth = month == null ? null
                : workout.startedAt.goe(month.atDay(1).atStartOfDay(KST).toInstant())
                        .and(workout.startedAt.lt(month.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant()));
        PageQuery query = PageQuery.of(page, limit);
        List<WorkoutSummaryResponse> rows = queryFactory
                .select(Projections.constructor(WorkoutSummaryResponse.class,
                        workout.id, workout.startedAt, workout.endedAt,
                        workout.activeDuration, workoutExercise.count().intValue()))
                .from(workout)
                .leftJoin(workout.exercises, workoutExercise)
                .where(workout.userId.eq(loginUserId), startedInMonth)
                .groupBy(workout.id, workout.startedAt, workout.endedAt, workout.activeDuration)
                .orderBy(workout.startedAt.desc(), workout.id.desc())
                .offset(query.offset())
                .limit(query.limit() + 1L)
                .fetch();

        return new PaginationResponse<>(
                rows.stream().limit(query.limit()).toList(),
                rows.size() > query.limit());
    }

    public List<WorkoutCalendarDayResponse> getWorkoutCalendar(UUID loginUserId, YearMonth month) {
        DateTemplate<LocalDate> startedDate = Expressions.dateTemplate(
                LocalDate.class, "cast({0} + 9 hour as LocalDate)", workout.startedAt);

        return queryFactory
                .select(Projections.constructor(WorkoutCalendarDayResponse.class,
                        startedDate, workout.count().intValue(),
                        workout.activeDuration.sumLong().intValue()))
                .from(workout)
                .where(workout.userId.eq(loginUserId),
                        workout.startedAt.goe(month.atDay(1).atStartOfDay(KST).toInstant()),
                        workout.startedAt.lt(month.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant()))
                .groupBy(startedDate)
                .orderBy(startedDate.asc())
                .fetch();
    }

    public PaginationResponse<ExerciseSetHistoryResponse> getExerciseSetHistories(
            UUID loginUserId,
            UUID exerciseId,
            int page,
            int limit
    ) {
        ExerciseEntity exercise = queryFactory
                .selectFrom(exerciseEntity)
                .where(exerciseEntity.id.eq(exerciseId))
                .fetchOne();
        if (exercise == null) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        PageQuery query = PageQuery.of(page, limit);
        List<WorkoutExerciseSet> personalRecords = findBestSets(loginUserId, List.of(exercise));
        List<WorkoutExerciseSet> sets = queryFactory
                .selectFrom(workoutExerciseSet)
                .where(workoutExerciseSet.userId.eq(loginUserId), workoutExerciseSet.exerciseId.eq(exerciseId))
                .orderBy(workoutExerciseSet.createdAt.desc(), workoutExerciseSet.id.desc())
                .offset(query.offset())
                .limit(query.limit() + 1L)
                .fetch();

        return new PaginationResponse<>(
                ExerciseSetHistoryResponse.of(sets.stream().limit(query.limit()).toList(), personalRecords),
                sets.size() > query.limit());
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout found = queryFactory
                .selectFrom(workout)
                .where(workout.id.eq(workoutId))
                .fetchOne();
        if (found == null) {
            throw new BusinessException(ErrorCode.WORKOUT_NOT_FOUND);
        }
        found.verifyOwner(loginUserId);
        List<ExerciseEntity> exercises = queryFactory
                .selectFrom(exerciseEntity)
                .where(exerciseEntity.id.in(found.exerciseIds()))
                .fetch();

        return WorkoutDetailResponse.of(found, exercises, findBestSets(loginUserId, exercises));
    }

    private List<WorkoutExerciseSet> findBestSets(UUID userId, Collection<ExerciseEntity> exercises) {
        List<WorkoutExerciseSet> bestSets = new ArrayList<>();
        for (ExerciseEntity exercise : exercises) {
            BooleanExpression recorded = switch (exercise.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.gt(BigDecimal.ZERO);
                case REPS_ONLY -> workoutExerciseSet.reps.gt(0);
                case DURATION -> workoutExerciseSet.duration.gt(0);
            };
            OrderSpecifier<?> bestFirst = switch (exercise.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.desc();
                case REPS_ONLY -> workoutExerciseSet.reps.desc();
                case DURATION -> workoutExerciseSet.duration.desc();
            };
            WorkoutExerciseSet best = queryFactory
                    .selectFrom(workoutExerciseSet)
                    .where(workoutExerciseSet.userId.eq(userId),
                            workoutExerciseSet.exerciseId.eq(exercise.getId()),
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
