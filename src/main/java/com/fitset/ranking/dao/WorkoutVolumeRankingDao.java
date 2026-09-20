package com.fitset.ranking.dao;

import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workout.domain.QWorkoutExercise.workoutExercise;
import static com.fitset.workout.domain.QWorkoutExerciseSet.workoutExerciseSet;

import com.fitset.common.page.PageQuery;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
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

    private static final NumberExpression<BigDecimal> VOLUME =
            workoutExerciseSet.weight.multiply(workoutExerciseSet.reps).sumBigDecimal();

    // 나보다 앞선 사람 수는 '사용자별 합계'를 다시 걸러야 나오는데, JPQL 은 FROM 절 서브쿼리를 못 쓴다.
    // Hibernate 의 파생 테이블 문법으로 적어 테이블명·UUID 바인딩을 하이버네이트에 맡긴다.
    private static final String COUNT_AHEAD = """
            select count(t.userId)
            from (
                select w.userId as userId, sum(s.weight * s.reps) as volume
                from WorkoutExerciseSet s
                    join WorkoutExercise we on we.id = s.workoutExercise.id
                    join Workout w on w.id = we.workout.id
                where w.startedAt >= :startInclusive and w.startedAt < :endExclusive
                    and s.weight is not null and s.reps is not null
                group by w.userId
            ) t
            where t.volume > :volume or (t.volume = :volume and t.userId < :userId)
            """;

    private final JPAQueryFactory queryFactory;
    private final EntityManager entityManager;

    public PaginationResponse<UserVolume> findPage(RankingWindow window, PageQuery pageQuery) {
        List<Tuple> rows = queryFactory
                .select(workout.userId, VOLUME)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(startedIn(window), weighted())
                .groupBy(workout.userId)
                .orderBy(VOLUME.desc(), workout.userId.asc())
                .offset((long) pageQuery.page() * pageQuery.limit())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new PaginationResponse<>(
                rows.stream().limit(pageQuery.limit()).map(this::toUserVolume).toList(),
                rows.size() > pageQuery.limit());
    }

    public BigDecimal findVolumeOwnedBy(UUID userId, RankingWindow window) {
        return queryFactory
                .select(VOLUME)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(workout.userId.eq(userId), startedIn(window), weighted())
                .fetchOne();
    }

    public int countParticipants(RankingWindow window) {
        Long count = queryFactory
                .select(workout.userId.countDistinct())
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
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
        return new UserVolume(row.get(workout.userId), row.get(VOLUME));
    }

    private BooleanExpression startedIn(RankingWindow window) {
        return workout.startedAt.goe(window.startInclusive())
                .and(workout.startedAt.lt(window.endExclusive()));
    }

    // 맨몸·시간 종목은 중량 볼륨을 만들지 않는다. 합계가 NULL 인 채로 줄에 서면 DB 마다 NULL 정렬이 달라 순위가 흔들린다.
    private BooleanExpression weighted() {
        return workoutExerciseSet.weight.isNotNull().and(workoutExerciseSet.reps.isNotNull());
    }
}
