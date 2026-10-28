package com.fitset.api;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.appconfig.GetAppConfigUseCase;
import com.fitset.api.auth.consent.GetConsentsUseCase;
import com.fitset.api.auth.consent.UpdateConsentsUseCase;
import com.fitset.api.auth.login.LoginUseCase;
import com.fitset.api.auth.login.LogoutUseCase;
import com.fitset.api.auth.login.RefreshTokenUseCase;
import com.fitset.api.auth.withdrawal.WithdrawUseCase;
import com.fitset.api.exercise.GetEquipmentsUseCase;
import com.fitset.api.exercise.GetExerciseUseCase;
import com.fitset.api.exercise.GetExercisesUseCase;
import com.fitset.api.exercise.GetMusclesUseCase;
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
import com.fitset.api.routine.CreateRoutineUseCase;
import com.fitset.api.routine.DeleteRoutineUseCase;
import com.fitset.api.routine.GetRoutineUseCase;
import com.fitset.api.routine.GetRoutinesUseCase;
import com.fitset.api.routine.UpdateRoutineUseCase;
import com.fitset.api.social.block.CreateBlockUseCase;
import com.fitset.api.social.block.DeleteBlockUseCase;
import com.fitset.api.social.block.GetBlocksUseCase;
import com.fitset.api.social.comment.CreateCommentUseCase;
import com.fitset.api.social.comment.DeleteCommentUseCase;
import com.fitset.api.social.comment.LikeCommentUseCase;
import com.fitset.api.social.comment.UnlikeCommentUseCase;
import com.fitset.api.social.feed.GetFeedsUseCase;
import com.fitset.api.social.feed.GetUserFeedsUseCase;
import com.fitset.api.social.feed.LikeFeedUseCase;
import com.fitset.api.social.feed.UnlikeFeedUseCase;
import com.fitset.api.social.follow.CreateFollowUseCase;
import com.fitset.api.social.follow.DeleteFollowUseCase;
import com.fitset.api.social.follow.GetFollowersUseCase;
import com.fitset.api.social.follow.GetFollowingsUseCase;
import com.fitset.api.social.member.GetRecommendedUsersUseCase;
import com.fitset.api.social.member.GetSocialProfileUseCase;
import com.fitset.api.social.member.GetUsersUseCase;
import com.fitset.api.user.body.CreateBodyWeightHistoryUseCase;
import com.fitset.api.user.body.DeleteBodyWeightHistoryUseCase;
import com.fitset.api.user.body.GetBodyWeightHistoriesUseCase;
import com.fitset.api.user.option.GetAvoidedMusclesUseCase;
import com.fitset.api.user.option.GetSettingUseCase;
import com.fitset.api.user.option.UpdateAvoidedMusclesUseCase;
import com.fitset.api.user.option.UpdateSettingUseCase;
import com.fitset.api.user.profile.CreateProfileUseCase;
import com.fitset.api.user.profile.GetProfileUseCase;
import com.fitset.api.user.profile.UpdateProfileUseCase;
import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.DeleteWorkoutUseCase;
import com.fitset.api.workout.GetWorkoutUseCase;
import com.fitset.api.workout.GetWorkoutsUseCase;
import com.fitset.api.workout.UpdateWorkoutUseCase;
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
    protected LoginUseCase loginUseCase;
    @MockitoBean
    protected RefreshTokenUseCase refreshTokenUseCase;
    @MockitoBean
    protected LogoutUseCase logoutUseCase;
    @MockitoBean
    protected WithdrawUseCase withdrawUseCase;
    @MockitoBean
    protected GetConsentsUseCase getConsentsUseCase;
    @MockitoBean
    protected UpdateConsentsUseCase updateConsentsUseCase;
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
    protected GetFeedsUseCase getFeedsUseCase;
    @MockitoBean
    protected GetUserFeedsUseCase getUserFeedsUseCase;
    @MockitoBean
    protected CreateCommentUseCase createCommentUseCase;
    @MockitoBean
    protected DeleteCommentUseCase deleteCommentUseCase;
    @MockitoBean
    protected LikeFeedUseCase likeFeedUseCase;
    @MockitoBean
    protected UnlikeFeedUseCase unlikeFeedUseCase;
    @MockitoBean
    protected LikeCommentUseCase likeCommentUseCase;
    @MockitoBean
    protected UnlikeCommentUseCase unlikeCommentUseCase;
    @MockitoBean
    protected GetSocialProfileUseCase getSocialProfileUseCase;
    @MockitoBean
    protected GetUsersUseCase getUsersUseCase;
    @MockitoBean
    protected GetRecommendedUsersUseCase getRecommendedUsersUseCase;
    @MockitoBean
    protected CreateFollowUseCase createFollowUseCase;
    @MockitoBean
    protected DeleteFollowUseCase deleteFollowUseCase;
    @MockitoBean
    protected GetFollowersUseCase getFollowersUseCase;
    @MockitoBean
    protected GetFollowingsUseCase getFollowingsUseCase;
    @MockitoBean
    protected GetBlocksUseCase getBlocksUseCase;
    @MockitoBean
    protected CreateBlockUseCase createBlockUseCase;
    @MockitoBean
    protected DeleteBlockUseCase deleteBlockUseCase;
    @MockitoBean
    protected GetProfileUseCase getProfileUseCase;
    @MockitoBean
    protected CreateProfileUseCase createProfileUseCase;
    @MockitoBean
    protected UpdateProfileUseCase updateProfileUseCase;
    @MockitoBean
    protected CreateBodyWeightHistoryUseCase createBodyWeightHistoryUseCase;
    @MockitoBean
    protected GetBodyWeightHistoriesUseCase getBodyWeightHistoriesUseCase;
    @MockitoBean
    protected DeleteBodyWeightHistoryUseCase deleteBodyWeightHistoryUseCase;
    @MockitoBean
    protected GetAvoidedMusclesUseCase getAvoidedMusclesUseCase;
    @MockitoBean
    protected UpdateAvoidedMusclesUseCase updateAvoidedMusclesUseCase;
    @MockitoBean
    protected GetSettingUseCase getSettingUseCase;
    @MockitoBean
    protected UpdateSettingUseCase updateSettingUseCase;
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

    protected ResultHandler document(String identifier, ResourceSnippetParameters parameters) {
        return MockMvcRestDocumentation.document(identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
