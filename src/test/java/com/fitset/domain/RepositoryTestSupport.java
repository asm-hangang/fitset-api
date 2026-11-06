package com.fitset.domain;

import com.fitset.domain.app.config.AppConfigRepository;
import com.fitset.domain.auth.account.UserRepository;
import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.equipment.EquipmentCategory;
import com.fitset.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutQueryDslRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.workout.WorkoutFixture;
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
        Workout workout = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId()));
        return feedRepository.save(FeedFixture.feedOf(workout, visibility, hideWeight)).getId();
    }
}
