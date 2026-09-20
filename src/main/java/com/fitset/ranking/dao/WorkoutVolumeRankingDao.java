package com.fitset.ranking.dao;

import com.fitset.common.page.PageQuery;
import com.fitset.common.page.PageSlice;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.workout.entity.QWorkoutEntity;
import com.fitset.workout.entity.QWorkoutExerciseEntity;
import com.fitset.workout.entity.QWorkoutExerciseSetEntity;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutVolumeRankingDao {

    private static final QWorkoutEntity WORKOUT = QWorkoutEntity.workoutEntity;
    private static final QWorkoutExerciseEntity WORKOUT_EXERCISE = QWorkoutExerciseEntity.workoutExerciseEntity;
    private static final QWorkoutExerciseSetEntity EXERCISE_SET = QWorkoutExerciseSetEntity.workoutExerciseSetEntity;

    private static final NumberExpression<BigDecimal> VOLUME =
            EXERCISE_SET.weight.multiply(EXERCISE_SET.reps).sumBigDecimal();

    // 나보다 앞선 사람 수는 '사용자별 합계'를 다시 걸러야 나오는데, JPQL 은 FROM 절 서브쿼리를 못 쓴다.
    // Hibernate 의 파생 테이블 문법으로 적어 테이블명·UUID 바인딩을 하이버네이트에 맡긴다.
    private static final String COUNT_AHEAD = """
            select count(t.userId)
            from (
                select w.userId as userId, sum(s.weight * s.reps) as volume
                from WorkoutExerciseSetEntity s
                    join WorkoutExerciseEntity we on we.id = s.workoutExerciseId
                    join WorkoutEntity w on w.id = we.workoutId
                where w.startedAt >= :startInclusive and w.startedAt < :endExclusive
                    and s.weight is not null and s.reps is not null
                group by w.userId
            ) t
            where t.volume > :volume or (t.volume = :volume and t.userId < :userId)
            """;

    private final JPAQueryFactory queryFactory;
    private final EntityManager entityManager;

    public PageSlice<UserVolume> findPage(RankingWindow window, PageQuery pageQuery) {
        List<Tuple> rows = queryFactory
                .select(WORKOUT.userId, VOLUME)
                .from(EXERCISE_SET)
                .join(WORKOUT_EXERCISE).on(WORKOUT_EXERCISE.id.eq(EXERCISE_SET.workoutExerciseId))
                .join(WORKOUT).on(WORKOUT.id.eq(WORKOUT_EXERCISE.workoutId))
                .where(startedIn(window), weighted())
                .groupBy(WORKOUT.userId)
                .orderBy(VOLUME.desc(), WORKOUT.userId.asc())
                .offset((long) pageQuery.page() * pageQuery.limit())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        boolean hasNext = rows.size() > pageQuery.limit();
        return new PageSlice<>(rows.stream().limit(pageQuery.limit()).map(this::toUserVolume).toList(), hasNext);
    }

    public BigDecimal findVolumeOwnedBy(UUID userId, RankingWindow window) {
        return queryFactory
                .select(VOLUME)
                .from(EXERCISE_SET)
                .join(WORKOUT_EXERCISE).on(WORKOUT_EXERCISE.id.eq(EXERCISE_SET.workoutExerciseId))
                .join(WORKOUT).on(WORKOUT.id.eq(WORKOUT_EXERCISE.workoutId))
                .where(WORKOUT.userId.eq(userId), startedIn(window), weighted())
                .fetchOne();
    }

    public int countParticipants(RankingWindow window) {
        Long count = queryFactory
                .select(WORKOUT.userId.countDistinct())
                .from(EXERCISE_SET)
                .join(WORKOUT_EXERCISE).on(WORKOUT_EXERCISE.id.eq(EXERCISE_SET.workoutExerciseId))
                .join(WORKOUT).on(WORKOUT.id.eq(WORKOUT_EXERCISE.workoutId))
                .where(startedIn(window), weighted())
                .fetchOne();

        return count == null ? 0 : count.intValue();
    }

    public int countAhead(UUID userId, BigDecimal volume, RankingWindow window) {
        return entityManager.createQuery(COUNT_AHEAD, Long.class)
                .setParameter("startInclusive", window.startInclusive())
                .setParameter("endExclusive", window.endExclusive())
                .setParameter("volume", volume)
                .setParameter("userId", userId)
                .getSingleResult()
                .intValue();
    }

    private UserVolume toUserVolume(Tuple row) {
        return new UserVolume(row.get(WORKOUT.userId), row.get(VOLUME));
    }

    private BooleanExpression startedIn(RankingWindow window) {
        return WORKOUT.startedAt.goe(window.startInclusive())
                .and(WORKOUT.startedAt.lt(window.endExclusive()));
    }

    // 맨몸·시간 종목은 중량 볼륨을 만들지 않는다. 합계가 NULL 인 채로 줄에 서면 DB 마다 NULL 정렬이 달라 순위가 흔들린다.
    private BooleanExpression weighted() {
        return EXERCISE_SET.weight.isNotNull().and(EXERCISE_SET.reps.isNotNull());
    }
}
