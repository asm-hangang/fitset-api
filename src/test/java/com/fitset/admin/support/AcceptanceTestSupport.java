package com.fitset.admin.support;

import com.fitset.FitsetApplication;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.notification.repository.NotificationRepository;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.web.JwtAuthenticationFilter;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(classes = FitsetApplication.class)
@Transactional
public abstract class AcceptanceTestSupport {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected UserProfileRepository userProfileRepository;

    @Autowired
    protected AdminAccountRepository adminAccountRepository;

    @Autowired
    protected FollowRepository followRepository;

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
    protected ReportRepository reportRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    @Autowired
    protected AppConfigRepository appConfigRepository;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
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
        exerciseMuscleRepository.saveAll(
                ExerciseFixture.benchPressMuscles(bench.getId(), chest.getId(), triceps.getId()));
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
        return feedRepository
                .save(FeedFixture.feedOf(workout, visibility, hideWeight))
                .getId();
    }
}
