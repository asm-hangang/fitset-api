package com.fitset;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset._config.JwtAuthenticationFilter;
import com.fitset.auth.jwt.JwtProvider;
import com.fitset.appconfig.usecase.AdminUpdateAppConfigUseCase;
import com.fitset.appconfig.usecase.GetAppConfigUseCase;
import com.fitset.auth.service.AdminAuthService;
import com.fitset.auth.service.AuthService;
import com.fitset.auth.service.ConsentService;
import com.fitset.auth.service.WithdrawalService;
import com.fitset.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.exercise.usecase.GetExerciseUseCase;
import com.fitset.exercise.usecase.GetExercisesUseCase;
import com.fitset.exercise.usecase.GetMusclesUseCase;
import com.fitset.mlmodel.usecase.GetLatestModelsUseCase;
import com.fitset.notification.service.NotificationService;
import com.fitset.notification.service.PushTokenService;
import com.fitset.ranking.service.WorkoutDurationRankingService;
import com.fitset.ranking.service.WorkoutVolumeRankingService;
import com.fitset.recovery.service.MuscleRecoveryService;
import com.fitset.report.service.ReportService;
import com.fitset.social.service.BlockService;
import com.fitset.social.service.FeedQueryService;
import com.fitset.social.service.FeedService;
import com.fitset.social.service.FollowService;
import com.fitset.social.service.SocialProfileService;
import com.fitset.stats.service.ServiceMetricsService;
import com.fitset.user.service.BodyWeightHistoryService;
import com.fitset.user.service.UserAvoidedMuscleService;
import com.fitset.user.service.UserProfileService;
import com.fitset.user.service.UserSettingService;
import com.fitset.workout.usecase.CreateWorkoutUseCase;
import com.fitset.workout.usecase.DeleteWorkoutUseCase;
import com.fitset.workout.usecase.GetWorkoutUseCase;
import com.fitset.workout.usecase.GetWorkoutsUseCase;
import com.fitset.workout.usecase.UpdateWorkoutUseCase;
import com.fitset.routine.usecase.CreateRoutineUseCase;
import com.fitset.routine.usecase.DeleteRoutineUseCase;
import com.fitset.routine.usecase.GetRoutineUseCase;
import com.fitset.routine.usecase.GetRoutinesUseCase;
import com.fitset.routine.usecase.UpdateRoutineUseCase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.restdocs.RestDocumentationContextProvider;
import org.springframework.restdocs.RestDocumentationExtension;
import org.springframework.restdocs.mockmvc.MockMvcRestDocumentation;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultHandler;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ExtendWith(RestDocumentationExtension.class)
public abstract class ApiDocumentTestSupport {

    protected static final UUID LOGIN_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000001");
    protected static final UUID LOGIN_ADMIN_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000a1");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    protected AdminAuthService adminAuthService;
    @MockitoBean
    protected GetAppConfigUseCase getAppConfigUseCase;
    @MockitoBean
    protected AdminUpdateAppConfigUseCase adminUpdateAppConfigUseCase;
    @MockitoBean
    protected AuthService authService;
    @MockitoBean
    protected WithdrawalService withdrawalService;
    @MockitoBean
    protected ConsentService consentService;
    @MockitoBean
    protected GetExercisesUseCase getExercisesUseCase;
    @MockitoBean
    protected GetExerciseUseCase getExerciseUseCase;
    @MockitoBean
    protected GetMusclesUseCase getMusclesUseCase;
    @MockitoBean
    protected GetEquipmentsUseCase getEquipmentsUseCase;
    @MockitoBean
    protected GetLatestModelsUseCase getLatestModelsUseCase;
    @MockitoBean
    protected PushTokenService pushTokenService;
    @MockitoBean
    protected NotificationService notificationService;
    @MockitoBean
    protected WorkoutVolumeRankingService workoutVolumeRankingService;
    @MockitoBean
    protected WorkoutDurationRankingService workoutDurationRankingService;
    @MockitoBean
    protected MuscleRecoveryService muscleRecoveryService;
    @MockitoBean
    protected ReportService reportService;
    @MockitoBean
    protected FeedQueryService feedQueryService;
    @MockitoBean
    protected FeedService feedService;
    @MockitoBean
    protected FollowService followService;
    @MockitoBean
    protected SocialProfileService socialProfileService;
    @MockitoBean
    protected BlockService blockService;
    @MockitoBean
    protected ServiceMetricsService serviceMetricsService;
    @MockitoBean
    protected UserProfileService userProfileService;
    @MockitoBean
    protected BodyWeightHistoryService bodyWeightHistoryService;
    @MockitoBean
    protected UserAvoidedMuscleService userAvoidedMuscleService;
    @MockitoBean
    protected UserSettingService userSettingService;
    @MockitoBean
    protected GetWorkoutsUseCase getWorkoutsUseCase;
    @MockitoBean
    protected GetWorkoutUseCase getWorkoutUseCase;
    @MockitoBean
    protected CreateWorkoutUseCase createWorkoutUseCase;
    @MockitoBean
    protected UpdateWorkoutUseCase updateWorkoutUseCase;
    @MockitoBean
    protected DeleteWorkoutUseCase deleteWorkoutUseCase;
    @MockitoBean
    protected GetRoutinesUseCase getRoutinesUseCase;
    @MockitoBean
    protected GetRoutineUseCase getRoutineUseCase;
    @MockitoBean
    protected CreateRoutineUseCase createRoutineUseCase;
    @MockitoBean
    protected UpdateRoutineUseCase updateRoutineUseCase;
    @MockitoBean
    protected DeleteRoutineUseCase deleteRoutineUseCase;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc(RestDocumentationContextProvider restDocumentation) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .apply(documentationConfiguration(restDocumentation))
                .build();
    }

    protected String bearer() {
        return "Bearer " + jwtProvider.createAccessToken(LOGIN_USER_ID);
    }

    protected String adminBearer() {
        return "Bearer " + jwtProvider.createAdminAccessToken(LOGIN_ADMIN_ID);
    }

    protected ResultHandler document(String identifier, ResourceSnippetParameters parameters) {
        return MockMvcRestDocumentation.document(identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
