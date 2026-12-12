package com.fitset.global.support;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.app.service.AdminAppConfigService;
import com.fitset.admin.auth.service.AdminAccessLogService;
import com.fitset.admin.auth.service.AdminAuthService;
import com.fitset.admin.exercise.service.AdminExerciseService;
import com.fitset.admin.metrics.service.AdminAppMetricsService;
import com.fitset.admin.metrics.service.AdminDashboardService;
import com.fitset.admin.metrics.service.AdminMetricsService;
import com.fitset.admin.report.service.AdminReportService;
import com.fitset.admin.social.service.AdminContentService;
import com.fitset.admin.social.service.AdminFanOutDeadLetterService;
import com.fitset.admin.user.service.AdminUserService;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.app.service.MlModelService;
import com.fitset.core.auth.service.AuthenticationService;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.core.auth.service.TokenService;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.notification.service.NotificationService;
import com.fitset.core.notification.service.PushService;
import com.fitset.core.ranking.service.RankingBoardService;
import com.fitset.core.ranking.service.RankingService;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.legacy.service.LegacyWorkoutFeedService;
import com.fitset.core.social.service.BlockService;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedFanOutService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedQueryService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.social.service.MemberService;
import com.fitset.core.social.service.WorkoutDetailService;
import com.fitset.core.training.service.MuscleRecoveryService;
import com.fitset.core.training.service.RoutineService;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.core.user.service.ProfileRegistrationService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.core.user.service.UserPreferenceService;
import com.fitset.global.infra.slack.SlackErrorNotifier;
import com.fitset.global.security.token.JwtConfig;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.web.JwtAuthenticationFilter;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.restdocs.RestDocumentationContextProvider;
import org.springframework.restdocs.RestDocumentationExtension;
import org.springframework.restdocs.mockmvc.MockMvcRestDocumentation;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultHandler;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@WebMvcTest
@Import(JwtConfig.class)
@Tag("document")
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
    protected AppConfigService appConfigService;

    @MockitoBean
    protected AuthenticationService authenticationService;

    @MockitoBean
    protected TokenService tokenService;

    @MockitoBean
    protected ConsentService consentService;

    @MockitoBean
    protected ExerciseService exerciseService;

    @MockitoBean
    protected MlModelService mlModelService;

    @MockitoBean
    protected PushService pushService;

    @MockitoBean
    protected NotificationService notificationService;

    @MockitoBean
    protected RankingService rankingService;

    @MockitoBean
    protected RankingBoardService rankingBoardService;

    @MockitoBean
    protected MuscleRecoveryService muscleRecoveryService;

    @MockitoBean
    protected ReportService reportService;

    @MockitoBean
    protected FeedQueryService feedQueryService;

    @MockitoBean
    protected FeedLikeService feedLikeService;

    @MockitoBean
    protected CommentService commentService;

    @MockitoBean
    protected MemberService memberService;

    @MockitoBean
    protected FollowService followService;

    @MockitoBean
    protected BlockService blockService;

    @MockitoBean
    protected ProfileService profileService;

    @MockitoBean
    protected ProfileRegistrationService profileRegistrationService;

    @MockitoBean
    protected BodyWeightService bodyWeightService;

    @MockitoBean
    protected UserPreferenceService userPreferenceService;

    @MockitoBean
    protected WorkoutService workoutService;

    @MockitoBean
    protected WorkoutDetailService workoutDetailService;

    @MockitoBean
    protected LegacyWorkoutFeedService legacyWorkoutFeedService;

    @MockitoBean
    protected RoutineService routineService;

    @MockitoBean
    protected AdminAuthService adminAuthService;

    @MockitoBean
    protected AdminAccessLogService adminAccessLogService;

    @MockitoBean
    protected AdminAppConfigService adminAppConfigService;

    @MockitoBean
    protected AdminAppMetricsService adminAppMetricsService;

    @MockitoBean
    protected AdminExerciseService adminExerciseService;

    @MockitoBean
    protected AdminReportService adminReportService;

    @MockitoBean
    protected AdminContentService adminContentService;

    @MockitoBean
    protected AdminFanOutDeadLetterService adminFanOutDeadLetterService;

    @MockitoBean
    protected AdminDashboardService adminDashboardService;

    @MockitoBean
    protected AdminMetricsService adminMetricsService;

    @MockitoBean
    protected AdminUserService adminUserService;

    @MockitoBean
    private FeedFanOutService feedFanOutService;

    @MockitoBean
    private FeedReactionCountService feedReactionCountService;

    @MockitoBean
    private SlackErrorNotifier slackErrorNotifier;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc(RestDocumentationContextProvider restDocumentation) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .apply(documentationConfiguration(restDocumentation))
                .build();
    }

    protected String adminBearer() {
        return "Bearer " + jwtProvider.createAdminAccessToken(LOGIN_ADMIN_ID);
    }

    protected String bearer() {
        return "Bearer " + jwtProvider.createAccessToken(LOGIN_USER_ID);
    }

    protected ResultHandler document(String identifier, ResourceSnippetParameters parameters) {
        return MockMvcRestDocumentation.document(
                identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
