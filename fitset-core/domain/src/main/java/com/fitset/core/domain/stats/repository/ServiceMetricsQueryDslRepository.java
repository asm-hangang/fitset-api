package com.fitset.core.domain.stats.repository;

import static com.fitset.core.domain.auth.QSocialUser.socialUser;
import static com.fitset.core.domain.workout.QWorkout.workout;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.DateExpression;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ServiceMetricsQueryDslRepository {

    private static final DateExpression<LocalDate> SIGNUP_DATE =
            Expressions.dateTemplate(LocalDate.class, "cast({0} + 9 hour as LocalDate)", socialUser.createdAt);
    private static final DateExpression<LocalDate> WORKOUT_DATE =
            Expressions.dateTemplate(LocalDate.class, "cast({0} + 9 hour as LocalDate)", workout.startedAt);

    private final JPAQueryFactory queryFactory;

    public List<DailySignup> findDailySignups(MetricsPeriod period) {
        return queryFactory
                .select(Projections.constructor(DailySignup.class, SIGNUP_DATE, socialUser.count()))
                .from(socialUser)
                .where(socialUser.createdAt.goe(period.startInclusive()))
                .groupBy(SIGNUP_DATE)
                .fetch();
    }

    public List<DailyWorkout> findDailyWorkouts(MetricsPeriod period) {
        return queryFactory
                .select(Projections.constructor(
                        DailyWorkout.class, WORKOUT_DATE, workout.count(), workout.userId.countDistinct()))
                .from(workout)
                .where(workout.startedAt.goe(period.startInclusive()), workout.deletedAt.isNull())
                .groupBy(WORKOUT_DATE)
                .fetch();
    }
}
