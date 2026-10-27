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
import com.fitset.auth.usecase.AdminGetMeUseCase;
import com.fitset.auth.usecase.AdminLoginUseCase;
import com.fitset.auth.usecase.GetConsentsUseCase;
import com.fitset.auth.usecase.LoginUseCase;
import com.fitset.auth.usecase.LogoutUseCase;
import com.fitset.auth.usecase.RefreshTokenUseCase;
import com.fitset.auth.usecase.UpdateConsentsUseCase;
import com.fitset.auth.usecase.WithdrawUseCase;
import com.fitset.exercise.usecase.AdminGetMusclesUseCase;
import com.fitset.exercise.usecase.AdminUpdateEquipmentThumbnailUseCase;
import com.fitset.exercise.usecase.AdminUpdateEquipmentUseCase;
import com.fitset.exercise.usecase.AdminUpdateExerciseThumbnailUseCase;
import com.fitset.exercise.usecase.AdminUpdateExerciseUseCase;
import com.fitset.exercise.usecase.AdminUpdateMuscleThumbnailUseCase;
import com.fitset.exercise.usecase.AdminUpdateMuscleUseCase;
import com.fitset.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.exercise.usecase.GetExerciseUseCase;
import com.fitset.exercise.usecase.GetExercisesUseCase;
import com.fitset.exercise.usecase.GetMusclesUseCase;
import com.fitset.mlmodel.usecase.GetLatestModelsUseCase;
import com.fitset.notification.usecase.GetNotificationsUseCase;
import com.fitset.notification.usecase.GetUnreadNotificationCountUseCase;
import com.fitset.notification.usecase.RegisterPushTokenUseCase;
import com.fitset.notification.usecase.UpdateNotificationUseCase;
import com.fitset.notification.usecase.UpdateNotificationsUseCase;
import com.fitset.ranking.usecase.GetMyWorkoutDurationRankUseCase;
import com.fitset.ranking.usecase.GetMyWorkoutVolumeRankUseCase;
import com.fitset.ranking.usecase.GetWorkoutDurationRankingUseCase;
import com.fitset.ranking.usecase.GetWorkoutVolumeRankingUseCase;
import com.fitset.recovery.usecase.GetMuscleRecoveriesUseCase;
import com.fitset.report.usecase.AdminGetReportsUseCase;
import com.fitset.report.usecase.AdminUpdateReportUseCase;
import com.fitset.report.usecase.CreateReportUseCase;
import com.fitset.social.usecase.AdminDeleteCommentUseCase;
import com.fitset.social.usecase.AdminDeleteFeedUseCase;
import com.fitset.social.usecase.AdminGetLatestCommentsUseCase;
import com.fitset.social.usecase.AdminGetLatestFeedsUseCase;
import com.fitset.social.usecase.CreateBlockUseCase;
import com.fitset.social.usecase.CreateCommentUseCase;
import com.fitset.social.usecase.CreateFollowUseCase;
import com.fitset.social.usecase.DeleteBlockUseCase;
import com.fitset.social.usecase.DeleteCommentUseCase;
import com.fitset.social.usecase.DeleteFollowUseCase;
import com.fitset.social.usecase.GetBlocksUseCase;
import com.fitset.social.usecase.GetFeedsUseCase;
import com.fitset.social.usecase.GetFollowersUseCase;
import com.fitset.social.usecase.GetFollowingsUseCase;
import com.fitset.social.usecase.GetRecommendedUsersUseCase;
import com.fitset.social.usecase.GetSocialProfileUseCase;
import com.fitset.social.usecase.GetUserFeedsUseCase;
import com.fitset.social.usecase.GetUsersUseCase;
import com.fitset.social.usecase.LikeCommentUseCase;
import com.fitset.social.usecase.LikeFeedUseCase;
import com.fitset.social.usecase.UnlikeCommentUseCase;
import com.fitset.social.usecase.UnlikeFeedUseCase;
import com.fitset.stats.usecase.AdminGetDashboardUseCase;
import com.fitset.user.usecase.AdminGetUserUseCase;
import com.fitset.user.usecase.AdminGetUsersUseCase;
import com.fitset.user.usecase.CreateBodyWeightHistoryUseCase;
import com.fitset.user.usecase.CreateProfileUseCase;
import com.fitset.user.usecase.DeleteBodyWeightHistoryUseCase;
import com.fitset.user.usecase.GetAvoidedMusclesUseCase;
import com.fitset.user.usecase.GetBodyWeightHistoriesUseCase;
import com.fitset.user.usecase.GetProfileUseCase;
import com.fitset.user.usecase.GetSettingUseCase;
import com.fitset.user.usecase.UpdateAvoidedMusclesUseCase;
import com.fitset.user.usecase.UpdateProfileUseCase;
import com.fitset.user.usecase.UpdateSettingUseCase;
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
