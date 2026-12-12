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
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

@Repository
public class WorkoutVolumeRankingQueryDslRepository extends WorkoutRankingQueryDslRepository {

    private static final NumberExpression<BigDecimal> VOLUME = workout.totalVolume.sumBigDecimal();

    public WorkoutVolumeRankingQueryDslRepository(JPAQueryFactory queryFactory) {
        super(queryFactory);
    }

    public Slice<UserVolume> findPage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        List<Tuple> rows = queryFactory
                .select(workout.userId, VOLUME)
                .from(workout)
                .where(eligibleFor(window, audience))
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
                .where(eligibleIn(window))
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
                .where(workout.userId.eq(userId), eligibleIn(window))
                .fetchOne();
    }

    public int countAhead(UUID userId, BigDecimal volume, RankingWindow window, RankingAudience audience) {
        return queryFactory
                .select(workout.userId)
                .from(workout)
                .where(eligibleFor(window, audience))
                .groupBy(workout.userId)
                .having(VOLUME.gt(volume).or(VOLUME.eq(volume).and(workout.userId.lt(userId))))
                .fetch()
                .size();
    }

    private UserVolume toUserVolume(Tuple row) {
        return new UserVolume(row.get(workout.userId), row.get(VOLUME));
    }

    @Override
    protected BooleanExpression eligibleIn(RankingWindow window) {
        return super.eligibleIn(window).and(workout.totalVolume.gt(BigDecimal.ZERO));
    }
}
