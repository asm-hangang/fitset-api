package com.fitset.api;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.appconfig.GetAppConfigUseCase;
import com.fitset.api.auth.consent.ConsentService;
import com.fitset.api.auth.login.LoginService;
import com.fitset.api.auth.withdrawal.WithdrawalService;
import com.fitset.api.exercise.ExerciseService;
import com.fitset.api.mlmodel.GetLatestModelsUseCase;
import com.fitset.api.notification.inbox.GetNotificationsUseCase;
import com.fitset.api.notification.inbox.GetUnreadNotificationCountUseCase;
import com.fitset.api.notification.inbox.UpdateNotificationUseCase;
import com.fitset.api.notification.inbox.UpdateNotificationsUseCase;
import com.fitset.api.notification.push.RegisterPushTokenUseCase;
import com.fitset.api.ranking.GetMyWorkoutDurationRankUseCase;
import com.fitset.api.ranking.GetMyWorkoutVolumeRankUseCase;
import com.fitset.api.ranking.GetWorkoutDurationRankingUseCase;
import com.fitset.api.ranking.GetWorkoutVolumeRankingUseCase;
import com.fitset.api.recovery.GetMuscleRecoveriesUseCase;
import com.fitset.api.report.CreateReportUseCase;
import com.fitset.api.routine.RoutineService;
import com.fitset.api.social.block.BlockService;
import com.fitset.api.social.comment.CommentService;
import com.fitset.api.social.feed.FeedService;
import com.fitset.api.social.follow.FollowService;
import com.fitset.api.social.member.MemberService;
import com.fitset.api.user.body.BodyWeightService;
import com.fitset.api.user.option.OptionService;
import com.fitset.api.user.profile.ProfileService;
import com.fitset.api.workout.WorkoutService;
import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import com.fitset.core.infra.jwt.JwtProvider;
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

@SpringBootTest(classes = FitsetApiApplication.class)
@ExtendWith(RestDocumentationExtension.class)
public abstract class ApiDocumentTestSupport {

    protected static final UUID LOGIN_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000001");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    protected GetAppConfigUseCase getAppConfigUseCase;
    @MockitoBean
    protected LoginService loginService;
    @MockitoBean
    protected WithdrawalService withdrawalService;
    @MockitoBean
    protected ConsentService consentService;
    @MockitoBean
    protected ExerciseService exerciseService;
    @MockitoBean
    protected GetLatestModelsUseCase getLatestModelsUseCase;
    @MockitoBean
    protected RegisterPushTokenUseCase registerPushTokenUseCase;
    @MockitoBean
    protected GetNotificationsUseCase getNotificationsUseCase;
    @MockitoBean
    protected GetUnreadNotificationCountUseCase getUnreadNotificationCountUseCase;
    @MockitoBean
    protected UpdateNotificationUseCase updateNotificationUseCase;
    @MockitoBean
    protected UpdateNotificationsUseCase updateNotificationsUseCase;
    @MockitoBean
    protected GetWorkoutVolumeRankingUseCase getWorkoutVolumeRankingUseCase;
    @MockitoBean
    protected GetMyWorkoutVolumeRankUseCase getMyWorkoutVolumeRankUseCase;
    @MockitoBean
    protected GetWorkoutDurationRankingUseCase getWorkoutDurationRankingUseCase;
    @MockitoBean
    protected GetMyWorkoutDurationRankUseCase getMyWorkoutDurationRankUseCase;
    @MockitoBean
    protected GetMuscleRecoveriesUseCase getMuscleRecoveriesUseCase;
    @MockitoBean
    protected CreateReportUseCase createReportUseCase;
    @MockitoBean
    protected FeedService feedService;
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
    protected BodyWeightService bodyWeightService;
    @MockitoBean
    protected OptionService optionService;
    @MockitoBean
    protected WorkoutService workoutService;
    @MockitoBean
    protected RoutineService routineService;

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

    protected ResultHandler document(String identifier, ResourceSnippetParameters parameters) {
        return MockMvcRestDocumentation.document(identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
