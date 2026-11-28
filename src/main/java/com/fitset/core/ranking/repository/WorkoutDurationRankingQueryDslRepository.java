package com.fitset.core.ranking.repository;

import static com.fitset.core.training.domain.QWorkout.workout;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.global.common.PageQuery;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutDurationRankingQueryDslRepository {

    private static final NumberExpression<Long> DURATION = workout.activeDuration.sumLong();

    private final JPAQueryFactory queryFactory;

    public Slice<UserDuration> findPage(
            RankingWindow window,
            RankingAudience audience,
            PageQuery pageQuery
    ) {
        List<Tuple> rows = queryFactory
                .select(workout.userId, DURATION)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), within(audience))
                .groupBy(workout.userId)
                .orderBy(DURATION.desc(), workout.userId.asc())
                .offset(pageQuery.offset())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new SliceImpl<>(
                rows.stream().limit(pageQuery.limit()).map(this::toUserDuration).toList(),
                pageQuery.toPageRequest(),
                rows.size() > pageQuery.limit());
    }

    public List<UserDuration> findAll(RankingWindow window) {
        return queryFactory
                .select(workout.userId, DURATION)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull())
                .groupBy(workout.userId)
                .fetch()
                .stream()
                .map(this::toUserDuration)
                .toList();
    }

    public @Nullable Long findDurationOwnedBy(UUID userId, RankingWindow window) {
        return queryFactory
                .select(DURATION)
                .from(workout)
                .where(workout.userId.eq(userId), startedIn(window), workout.deletedAt.isNull())
                .fetchOne();
    }

    public int countParticipants(RankingWindow window, RankingAudience audience) {
        Long count = queryFactory
                .select(workout.userId.countDistinct())
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), within(audience))
                .fetchOne();

        return count == null ? 0 : count.intValue();
    }

    public int countAhead(UUID userId, long duration, RankingWindow window, RankingAudience audience) {
        return queryFactory
                .select(workout.userId)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), within(audience))
                .groupBy(workout.userId)
                .having(DURATION.gt(duration).or(DURATION.eq(duration).and(workout.userId.lt(userId))))
                .fetch()
                .size();
    }

    private UserDuration toUserDuration(Tuple row) {
        return new UserDuration(row.get(workout.userId), row.get(DURATION).intValue());
    }

    private BooleanExpression startedIn(RankingWindow window) {
        return workout.startedAt.goe(window.startInclusive())
                .and(workout.startedAt.lt(window.endExclusive()));
    }

    private @Nullable BooleanExpression within(RankingAudience audience) {
        return audience.restricted() ? workout.userId.in(audience.userIds()) : null;
    }
}
