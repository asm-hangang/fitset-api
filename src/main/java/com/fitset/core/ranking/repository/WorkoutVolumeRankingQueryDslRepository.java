package com.fitset.core.ranking.repository;

import static com.fitset.core.training.domain.QWorkout.workout;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.global.common.PageQuery;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutVolumeRankingQueryDslRepository {

    private static final NumberExpression<BigDecimal> VOLUME =
            workout.totalVolume.sumBigDecimal();

    private final JPAQueryFactory queryFactory;

    public Slice<UserVolume> findPage(
            RankingWindow window,
            RankingAudience audience,
            PageQuery pageQuery
    ) {
        List<Tuple> rows = queryFactory
                .select(workout.userId, VOLUME)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .groupBy(workout.userId)
                .orderBy(VOLUME.desc(), workout.userId.asc())
                .offset(pageQuery.offset())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new SliceImpl<>(
                rows.stream().limit(pageQuery.limit()).map(this::toUserVolume).toList(),
                pageQuery.toPageRequest(),
                rows.size() > pageQuery.limit());
    }

    public List<UserVolume> findAll(RankingWindow window) {
        return queryFactory
                .select(workout.userId, VOLUME)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), weighted())
                .groupBy(workout.userId)
                .fetch()
                .stream()
                .map(this::toUserVolume)
                .toList();
    }

    public @Nullable BigDecimal findVolumeOwnedBy(UUID userId, RankingWindow window) {
        return queryFactory
                .select(VOLUME)
                .from(workout)
                .where(workout.userId.eq(userId), startedIn(window), workout.deletedAt.isNull(), weighted())
                .fetchOne();
    }

    public int countParticipants(RankingWindow window, RankingAudience audience) {
        Long count = queryFactory
                .select(workout.userId.countDistinct())
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .fetchOne();

        return count == null ? 0 : count.intValue();
    }

    public int countAhead(UUID userId, BigDecimal volume, RankingWindow window, RankingAudience audience) {
        return queryFactory
                .select(workout.userId)
                .from(workout)
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .groupBy(workout.userId)
                .having(VOLUME.gt(volume).or(VOLUME.eq(volume).and(workout.userId.lt(userId))))
                .fetch()
                .size();
    }

    private UserVolume toUserVolume(Tuple row) {
        return new UserVolume(row.get(workout.userId), row.get(VOLUME));
    }

    private BooleanExpression startedIn(RankingWindow window) {
        return workout.startedAt.goe(window.startInclusive())
                .and(workout.startedAt.lt(window.endExclusive()));
    }

    private @Nullable BooleanExpression within(RankingAudience audience) {
        return audience.restricted() ? workout.userId.in(audience.userIds()) : null;
    }

    private BooleanExpression weighted() {
        return workout.totalVolume.gt(BigDecimal.ZERO);
    }
}
