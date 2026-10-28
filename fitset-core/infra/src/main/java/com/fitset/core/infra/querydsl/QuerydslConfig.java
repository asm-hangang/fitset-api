package com.fitset.core.infra.querydsl;

import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.ranking.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.recovery.MuscleRecoveryQueryDslRepository;
import com.fitset.core.domain.stats.ServiceMetricsQueryDslRepository;
import com.fitset.core.domain.workout.WorkoutQueryDslRepository;
import com.fitset.core.infra.FitsetConfig;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@Import({
        WorkoutQueryDslRepository.class,
        WorkoutDurationRankingQueryDslRepository.class,
        WorkoutVolumeRankingQueryDslRepository.class,
        MuscleRecoveryQueryDslRepository.class,
        ServiceMetricsQueryDslRepository.class,
})
public class QuerydslConfig implements FitsetConfig {

    @Bean
    public JPAQueryFactory jpaQueryFactory(EntityManager entityManager) {
        return new JPAQueryFactory(entityManager);
    }
}
