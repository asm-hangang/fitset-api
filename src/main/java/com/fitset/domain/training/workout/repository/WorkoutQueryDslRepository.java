package com.fitset.domain.training.workout.repository;

import static com.fitset.domain.training.workout.domain.QWorkout.workout;

import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutMonth;
import com.fitset.global.common.PageQuery;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutQueryDslRepository {

    private final JPAQueryFactory queryFactory;

    public Slice<Workout> findPage(
            UUID userId,
            @Nullable WorkoutMonth month,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery
    ) {
        BooleanExpression changedSince = updatedSince == null
                ? workout.deletedAt.isNull()
                : workout.updatedAt.gt(updatedSince);
        BooleanExpression ofRoutine = routineId == null ? null : workout.routineId.eq(routineId);
        BooleanExpression startedInMonth = month == null ? null
                : workout.startedAt.goe(month.startInclusive()).and(workout.startedAt.lt(month.endExclusive()));
        List<Workout> rows = queryFactory
                .selectFrom(workout)
                .where(workout.userId.eq(userId), changedSince, startedInMonth, ofRoutine)
                .orderBy(updatedSince == null
                        ? new OrderSpecifier[] {workout.startedAt.desc(), workout.id.desc()}
                        : new OrderSpecifier[] {workout.updatedAt.asc(), workout.id.asc()})
                .offset(pageQuery.offset())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new SliceImpl<>(
                rows.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                rows.size() > pageQuery.limit());
    }
}
