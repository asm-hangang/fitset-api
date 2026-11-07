package com.fitset.global.config;

import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.domain.training.workout.repository.WorkoutQueryDslRepository;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Import({
        WorkoutQueryDslRepository.class,
        WorkoutDurationRankingQueryDslRepository.class,
        WorkoutVolumeRankingQueryDslRepository.class,
})
@Configuration(proxyBeanMethods = false)
public class QuerydslConfig {

    @Bean
    public JPAQueryFactory jpaQueryFactory(EntityManager entityManager) {
        return new JPAQueryFactory(entityManager);
    }
}
