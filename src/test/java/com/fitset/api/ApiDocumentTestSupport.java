package com.fitset.api;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.FitsetApplication;
import com.fitset.domain.app.config.AppConfigService;
import com.fitset.domain.app.mlmodel.MlModelService;
import com.fitset.domain.auth.account.AccountService;
import com.fitset.domain.auth.consent.ConsentService;
import com.fitset.domain.auth.token.TokenService;
import com.fitset.domain.exercise.ExerciseService;
import com.fitset.domain.notification.NotificationService;
import com.fitset.domain.notification.push.PushService;
import com.fitset.domain.ranking.RankingService;
import com.fitset.domain.report.ReportService;
import com.fitset.domain.social.block.BlockService;
import com.fitset.domain.social.comment.CommentService;
import com.fitset.domain.social.feed.FeedService;
import com.fitset.domain.social.feed.detail.WorkoutDetailService;
import com.fitset.domain.social.feed.detail.legacy.LegacyWorkoutDetailService;
import com.fitset.domain.social.feed.like.FeedLikeService;
import com.fitset.domain.social.follow.FollowService;
import com.fitset.domain.social.member.MemberService;
import com.fitset.domain.training.recovery.MuscleRecoveryService;
import com.fitset.domain.training.routine.RoutineService;
import com.fitset.domain.training.workout.WorkoutService;
import com.fitset.domain.user.body.BodyWeightService;
import com.fitset.domain.user.option.OptionService;
import com.fitset.domain.user.profile.ProfileService;
import com.fitset.global.security.JwtAuthenticationFilter;
import com.fitset.global.security.JwtProvider;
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

@SpringBootTest(classes = FitsetApplication.class)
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
    protected AppConfigService appConfigService;
    @MockitoBean
    protected AccountService accountService;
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
    protected MuscleRecoveryService muscleRecoveryService;
    @MockitoBean
    protected ReportService reportService;
    @MockitoBean
    protected FeedService feedService;
    @MockitoBean
    protected WorkoutDetailService workoutDetailService;
    @MockitoBean
    protected LegacyWorkoutDetailService legacyWorkoutDetailService;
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
