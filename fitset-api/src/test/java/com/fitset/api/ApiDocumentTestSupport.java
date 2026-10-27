package com.fitset.api;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.appconfig.usecase.AdminUpdateAppConfigUseCase;
import com.fitset.api.appconfig.usecase.GetAppConfigUseCase;
import com.fitset.api.auth.usecase.AdminGetMeUseCase;
import com.fitset.api.auth.usecase.AdminLoginUseCase;
import com.fitset.api.auth.usecase.GetConsentsUseCase;
import com.fitset.api.auth.usecase.LoginUseCase;
import com.fitset.api.auth.usecase.LogoutUseCase;
import com.fitset.api.auth.usecase.RefreshTokenUseCase;
import com.fitset.api.auth.usecase.UpdateConsentsUseCase;
import com.fitset.api.auth.usecase.WithdrawUseCase;
import com.fitset.api.exercise.usecase.AdminGetMusclesUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateEquipmentThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateEquipmentUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateExerciseThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateExerciseUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateMuscleThumbnailUseCase;
import com.fitset.api.exercise.usecase.AdminUpdateMuscleUseCase;
import com.fitset.api.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.api.exercise.usecase.GetExerciseUseCase;
import com.fitset.api.exercise.usecase.GetExercisesUseCase;
import com.fitset.api.exercise.usecase.GetMusclesUseCase;
import com.fitset.api.mlmodel.usecase.GetLatestModelsUseCase;
import com.fitset.api.notification.usecase.GetNotificationsUseCase;
import com.fitset.api.notification.usecase.GetUnreadNotificationCountUseCase;
import com.fitset.api.notification.usecase.RegisterPushTokenUseCase;
import com.fitset.api.notification.usecase.UpdateNotificationUseCase;
import com.fitset.api.notification.usecase.UpdateNotificationsUseCase;
import com.fitset.api.ranking.usecase.GetMyWorkoutDurationRankUseCase;
import com.fitset.api.ranking.usecase.GetMyWorkoutVolumeRankUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutDurationRankingUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutVolumeRankingUseCase;
import com.fitset.api.recovery.usecase.GetMuscleRecoveriesUseCase;
import com.fitset.api.report.usecase.AdminGetReportsUseCase;
import com.fitset.api.report.usecase.AdminUpdateReportUseCase;
import com.fitset.api.report.usecase.CreateReportUseCase;
import com.fitset.api.routine.usecase.CreateRoutineUseCase;
import com.fitset.api.routine.usecase.DeleteRoutineUseCase;
import com.fitset.api.routine.usecase.GetRoutineUseCase;
import com.fitset.api.routine.usecase.GetRoutinesUseCase;
import com.fitset.api.routine.usecase.UpdateRoutineUseCase;
import com.fitset.api.social.usecase.AdminDeleteCommentUseCase;
import com.fitset.api.social.usecase.AdminDeleteFeedUseCase;
import com.fitset.api.social.usecase.AdminGetLatestCommentsUseCase;
import com.fitset.api.social.usecase.AdminGetLatestFeedsUseCase;
import com.fitset.api.social.usecase.CreateBlockUseCase;
import com.fitset.api.social.usecase.CreateCommentUseCase;
import com.fitset.api.social.usecase.CreateFollowUseCase;
import com.fitset.api.social.usecase.DeleteBlockUseCase;
import com.fitset.api.social.usecase.DeleteCommentUseCase;
import com.fitset.api.social.usecase.DeleteFollowUseCase;
import com.fitset.api.social.usecase.GetBlocksUseCase;
import com.fitset.api.social.usecase.GetFeedsUseCase;
import com.fitset.api.social.usecase.GetFollowersUseCase;
import com.fitset.api.social.usecase.GetFollowingsUseCase;
import com.fitset.api.social.usecase.GetRecommendedUsersUseCase;
import com.fitset.api.social.usecase.GetSocialProfileUseCase;
import com.fitset.api.social.usecase.GetUserFeedsUseCase;
import com.fitset.api.social.usecase.GetUsersUseCase;
import com.fitset.api.social.usecase.LikeCommentUseCase;
import com.fitset.api.social.usecase.LikeFeedUseCase;
import com.fitset.api.social.usecase.UnlikeCommentUseCase;
import com.fitset.api.social.usecase.UnlikeFeedUseCase;
import com.fitset.api.stats.usecase.AdminGetDashboardUseCase;
import com.fitset.api.user.usecase.AdminGetUserUseCase;
import com.fitset.api.user.usecase.AdminGetUsersUseCase;
import com.fitset.api.user.usecase.CreateBodyWeightHistoryUseCase;
import com.fitset.api.user.usecase.CreateProfileUseCase;
import com.fitset.api.user.usecase.DeleteBodyWeightHistoryUseCase;
import com.fitset.api.user.usecase.GetAvoidedMusclesUseCase;
import com.fitset.api.user.usecase.GetBodyWeightHistoriesUseCase;
import com.fitset.api.user.usecase.GetProfileUseCase;
import com.fitset.api.user.usecase.GetSettingUseCase;
import com.fitset.api.user.usecase.UpdateAvoidedMusclesUseCase;
import com.fitset.api.user.usecase.UpdateProfileUseCase;
import com.fitset.api.user.usecase.UpdateSettingUseCase;
import com.fitset.api.workout.usecase.CreateWorkoutUseCase;
import com.fitset.api.workout.usecase.DeleteWorkoutUseCase;
import com.fitset.api.workout.usecase.GetWorkoutUseCase;
import com.fitset.api.workout.usecase.GetWorkoutsUseCase;
import com.fitset.api.workout.usecase.UpdateWorkoutUseCase;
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
    protected static final UUID LOGIN_ADMIN_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000a1");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    protected AdminLoginUseCase adminLoginUseCase;
    @MockitoBean
    protected AdminGetMeUseCase adminGetMeUseCase;
    @MockitoBean
    protected GetAppConfigUseCase getAppConfigUseCase;
    @MockitoBean
    protected AdminUpdateAppConfigUseCase adminUpdateAppConfigUseCase;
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
    protected AdminGetMusclesUseCase adminGetMusclesUseCase;
    @MockitoBean
    protected AdminUpdateEquipmentUseCase adminUpdateEquipmentUseCase;
    @MockitoBean
    protected AdminUpdateEquipmentThumbnailUseCase adminUpdateEquipmentThumbnailUseCase;
    @MockitoBean
    protected AdminUpdateMuscleUseCase adminUpdateMuscleUseCase;
    @MockitoBean
    protected AdminUpdateMuscleThumbnailUseCase adminUpdateMuscleThumbnailUseCase;
    @MockitoBean
    protected AdminUpdateExerciseUseCase adminUpdateExerciseUseCase;
    @MockitoBean
    protected AdminUpdateExerciseThumbnailUseCase adminUpdateExerciseThumbnailUseCase;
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
    protected AdminGetReportsUseCase adminGetReportsUseCase;
    @MockitoBean
    protected AdminUpdateReportUseCase adminUpdateReportUseCase;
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
    protected AdminGetLatestFeedsUseCase adminGetLatestFeedsUseCase;
    @MockitoBean
    protected AdminDeleteFeedUseCase adminDeleteFeedUseCase;
    @MockitoBean
    protected AdminGetLatestCommentsUseCase adminGetLatestCommentsUseCase;
    @MockitoBean
    protected AdminDeleteCommentUseCase adminDeleteCommentUseCase;
    @MockitoBean
    protected AdminGetDashboardUseCase adminGetDashboardUseCase;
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
    protected AdminGetUsersUseCase adminGetUsersUseCase;
    @MockitoBean
    protected AdminGetUserUseCase adminGetUserUseCase;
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
