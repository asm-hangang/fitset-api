package com.fitset.core.ranking.repository;

import static com.fitset.core.training.domain.QWorkout.workout;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingWindow;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
abstract class WorkoutRankingQueryDslRepository {
    protected final JPAQueryFactory queryFactory;

    protected BooleanExpression eligibleIn(RankingWindow window) {
        return workout.startedAt
                .goe(window.startInclusive())
                .and(workout.startedAt.lt(window.endExclusive()))
                .and(workout.deletedAt.isNull());
    }

    protected BooleanExpression eligibleFor(RankingWindow window, RankingAudience audience) {
        BooleanExpression eligible = eligibleIn(window);
        return audience.restricted() ? eligible.and(workout.userId.in(audience.userIds())) : eligible;
    }

    public int countParticipants(RankingWindow window, RankingAudience audience) {
        Long count = queryFactory
                .select(workout.userId.countDistinct())
                .from(workout)
                .where(eligibleFor(window, audience))
                .fetchOne();

        return count == null ? 0 : count.intValue();
    }
}
