package com.fitset.api;

import com.fitset.api.config.ReferenceDataEtagFilter;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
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
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.PushTokenRepository;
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
import com.fitset.core.domain.user.option.UserSettingRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import com.fitset.core.infra.jwt.JwtProvider;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(classes = FitsetApiApplication.class)
@Transactional
public abstract class ApiIntegrationTestSupport {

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
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(bench.getId(), visibility, hideWeight)
                .toInput(userId);
        Workout workout = workoutRepository.save(WorkoutFixture.toWorkout(input));
        return feedRepository.save(CreateWorkoutMapper.toFeed(input, workout)).getId();
    }

    /** 워치 심박 요약과 공개 피드를 함께 심는다. 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든다. */
    protected UUID saveBenchWorkoutWithHeartRate(UUID userId, Exercise exercise, boolean hideHeartRate) {
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequestWithHeartRate(exercise.getId(), hideHeartRate)
                .toInput(userId);
        Workout workout = workoutRepository.save(WorkoutFixture.toWorkout(input));
        CreateWorkoutMapper.toHeartRate(input, workout).ifPresent(workoutHeartRateRepository::save);
        feedRepository.save(CreateWorkoutMapper.toFeed(input, workout));
        return workout.getId();
    }
}
