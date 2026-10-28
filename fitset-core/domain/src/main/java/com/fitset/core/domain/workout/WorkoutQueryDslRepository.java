package com.fitset.core.domain.workout;

import static com.fitset.core.domain.workout.QWorkout.workout;

import com.fitset.core.domain.common.dto.PageQuery;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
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

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final JPAQueryFactory queryFactory;

    public Slice<Workout> findPage(
            UUID userId,
            @Nullable YearMonth month,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery
    ) {
        BooleanExpression changedSince = updatedSince == null
                ? workout.deletedAt.isNull()
                : workout.updatedAt.gt(updatedSince);
        BooleanExpression ofRoutine = routineId == null ? null : workout.routineId.eq(routineId);
        BooleanExpression startedInMonth = month == null ? null
                : workout.startedAt.goe(month.atDay(1).atStartOfDay(KST).toInstant())
                        .and(workout.startedAt.lt(month.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant()));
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
