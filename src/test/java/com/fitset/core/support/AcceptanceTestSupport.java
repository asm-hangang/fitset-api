package com.fitset.core.support;

import com.fitset.FitsetApplication;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserConsentRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.notification.repository.NotificationRepository;
import com.fitset.core.notification.repository.PushTokenRepository;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutHeartRateRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.config.RedisTestContainerConfig;
import com.fitset.global.config.ReferenceDataEtagFilter;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.web.JwtAuthenticationFilter;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(classes = FitsetApplication.class)
@Import(RedisTestContainerConfig.class)
@Transactional
public abstract class AcceptanceTestSupport {

    @Autowired
    private WebApplicationContext context;

    // 통과형 필터라 공개 엔드포인트 테스트에 붙어도 응답이 달라지지 않는다. 401 은 인자 리졸버가 낸다.
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ReferenceDataEtagFilter referenceDataEtagFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected UserProfileRepository userProfileRepository;

    @Autowired
    protected UserSettingRepository userSettingRepository;

    @Autowired
    protected UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Autowired
    protected BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Autowired
    protected RefreshTokenRepository refreshTokenRepository;

    @Autowired
    protected UserConsentRepository userConsentRepository;

    @Autowired
    protected AdminAccountRepository adminAccountRepository;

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
    protected WorkoutHeartRateRepository workoutHeartRateRepository;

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
    protected PushTokenRepository pushTokenRepository;

    @Autowired
    protected AppConfigRepository appConfigRepository;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter, referenceDataEtagFilter)
                .build();
    }

    /** 팔로워 수 컬럼도 함께 올려 서비스가 팔로우할 때와 같은 상태로 심는다. */
    protected void saveFollow(UUID followerId, UUID followeeId) {
        followRepository.save(new Follow(followerId, followeeId));
        userProfileRepository.addFollowerCount(followeeId, 1);
    }

    protected String bearer(UUID userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    protected String adminBearer(UUID adminId) {
        return "Bearer " + jwtProvider.createAdminAccessToken(adminId);
    }

    protected Exercise saveBenchPress() {
        EquipmentCategory barbell = equipmentCategoryRepository.save(EquipmentCategoryFixture.barbellEntity());
        MuscleCategory chest = muscleCategoryRepository.save(MuscleCategoryFixture.chestEntity());
        MuscleCategory triceps = muscleCategoryRepository.save(MuscleCategoryFixture.tricepsEntity());
        Exercise bench = exerciseRepository.save(ExerciseFixture.benchPressEntity(barbell.getId()));
        exerciseMuscleRepository.saveAll(
                ExerciseFixture.benchPressMuscles(bench.getId(), chest.getId(), triceps.getId()));
        return bench;
    }

    /** 벤치프레스 종목·기록을 새로 심고 그 기록과 함께 만든 공개 피드. 한 테스트에서 피드를 여럿 심으면 종목을 받는 쪽을 쓴다. */
    protected UUID saveBenchFeed(UUID userId) {
        return saveBenchFeed(userId, saveBenchPress());
    }

    /** 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든다. */
    protected UUID saveBenchFeed(UUID userId, Exercise bench) {
        return saveBenchFeed(userId, bench, FeedVisibility.PUBLIC, false);
    }

    protected UUID saveBenchFeed(UUID userId, Exercise bench, FeedVisibility visibility, boolean hideWeight) {
        CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(bench.getId(), visibility, hideWeight);
        Workout workout = workoutRepository.save(WorkoutFixture.toWorkout(userId, request));
        return feedRepository.save(Feed.of(workout, request.toShare())).getId();
    }

    /** 워치 심박 요약과 공개 피드를 함께 심는다. 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든다. */
    protected UUID saveBenchWorkoutWithHeartRate(UUID userId, Exercise exercise, boolean hideHeartRate) {
        CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequestWithHeartRate(exercise.getId(), hideHeartRate);
        Workout workout = workoutRepository.save(WorkoutFixture.toWorkout(userId, request));
        request.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);
        feedRepository.save(Feed.of(workout, request.toShare()));
        return workout.getId();
    }
}
