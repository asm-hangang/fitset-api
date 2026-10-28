package com.fitset.core.domain;

import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.ranking.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutQueryDslRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({
        RepositoryTestSupport.QuerydslTestConfig.class,
        WorkoutQueryDslRepository.class,
        WorkoutDurationRankingQueryDslRepository.class,
        WorkoutVolumeRankingQueryDslRepository.class,
})
public abstract class RepositoryTestSupport {

    @Autowired
    protected EntityManager em;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected UserProfileRepository userProfileRepository;

    @Autowired
    protected UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Autowired
    protected BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Autowired
    protected UserConsentRepository userConsentRepository;

    @Autowired
    protected FollowRepository followRepository;

    @Autowired
    protected BlockRepository blockRepository;

    @Autowired
    protected FeedRepository feedRepository;

    @Autowired
    protected FeedLikeRepository feedLikeRepository;

    @Autowired
    protected FeedCommentRepository feedCommentRepository;

    @Autowired
    protected FeedCommentLikeRepository feedCommentLikeRepository;

    @Autowired
    protected WorkoutRepository workoutRepository;

    @Autowired
    protected ExerciseRepository exerciseRepository;

    @Autowired
    protected ExerciseMuscleRepository exerciseMuscleRepository;

    @Autowired
    protected EquipmentCategoryRepository equipmentCategoryRepository;

    @Autowired
    protected MuscleCategoryRepository muscleCategoryRepository;

    @Autowired
    protected RoutineRepository routineRepository;

    @Autowired
    protected ReportRepository reportRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    @Autowired
    protected AppConfigRepository appConfigRepository;

    @TestConfiguration(proxyBeanMethods = false)
    static class QuerydslTestConfig {

        @Bean
        JPAQueryFactory jpaQueryFactory(EntityManager entityManager) {
            return new JPAQueryFactory(entityManager);
        }
    }

    protected Exercise saveBenchPress() {
        EquipmentCategory barbell = equipmentCategoryRepository.save(EquipmentCategoryFixture.barbellEntity());
        MuscleCategory chest = muscleCategoryRepository.save(MuscleCategoryFixture.chestEntity());
        MuscleCategory triceps = muscleCategoryRepository.save(MuscleCategoryFixture.tricepsEntity());
        Exercise bench = exerciseRepository.save(ExerciseFixture.benchPressEntity(barbell.getId()));
        exerciseMuscleRepository.saveAll(ExerciseFixture.benchPressMuscles(bench.getId(), chest.getId(), triceps.getId()));
        return bench;
    }

    /** 벤치프레스 종목·기록을 새로 심고 그 기록과 함께 만든 공개 피드. 한 테스트에서 피드를 여럿 심으면 종목을 받는 쪽을 쓴다. */
    protected UUID saveBenchFeed(UUID userId) {
        return saveBenchFeed(userId, saveBenchPress());
    }

    protected UUID saveBenchFeed(UUID userId, Exercise bench) {
        return saveBenchFeed(userId, bench, FeedVisibility.PUBLIC, false);
    }

    protected UUID saveBenchFeed(UUID userId, Exercise bench, FeedVisibility visibility, boolean hideWeight) {
        Workout workout = workoutRepository.save(WorkoutFixture.benchWorkout(userId, bench.getId()));
        return feedRepository.save(FeedFixture.feedOf(workout, visibility, hideWeight)).getId();
    }
}
