package com.fitset.api;

import com.fitset.FitsetApplication;
import com.fitset.admin.repository.AdminAccountRepository;
import com.fitset.api.dto.CreateWorkoutRequest;
import com.fitset.domain.app.config.AppConfigRepository;
import com.fitset.domain.auth.account.UserRepository;
import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.equipment.EquipmentCategory;
import com.fitset.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.notification.push.PushTokenRepository;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.training.workout.WorkoutFixture;
import com.fitset.global.config.RedisTestContainerConfig;
import com.fitset.global.config.ReferenceDataEtagFilter;
import com.fitset.global.security.JwtAuthenticationFilter;
import com.fitset.global.security.JwtProvider;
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
        exerciseMuscleRepository.saveAll(ExerciseFixture.benchPressMuscles(bench.getId(), chest.getId(), triceps.getId()));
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
