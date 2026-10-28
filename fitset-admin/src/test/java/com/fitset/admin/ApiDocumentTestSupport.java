package com.fitset.admin;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.appconfig.AdminGetAppConfigUseCase;
import com.fitset.admin.appconfig.AdminUpdateAppConfigUseCase;
import com.fitset.admin.auth.AdminGetMeUseCase;
import com.fitset.admin.auth.AdminLoginUseCase;
import com.fitset.admin.exercise.AdminGetEquipmentsUseCase;
import com.fitset.admin.exercise.AdminGetExerciseUseCase;
import com.fitset.admin.exercise.AdminGetExercisesUseCase;
import com.fitset.admin.exercise.AdminGetMusclesUseCase;
import com.fitset.admin.exercise.AdminUpdateEquipmentThumbnailUseCase;
import com.fitset.admin.exercise.AdminUpdateEquipmentUseCase;
import com.fitset.admin.exercise.AdminUpdateExerciseThumbnailUseCase;
import com.fitset.admin.exercise.AdminUpdateExerciseUseCase;
import com.fitset.admin.exercise.AdminUpdateMuscleThumbnailUseCase;
import com.fitset.admin.exercise.AdminUpdateMuscleUseCase;
import com.fitset.admin.report.AdminGetReportsUseCase;
import com.fitset.admin.report.AdminUpdateReportUseCase;
import com.fitset.admin.social.AdminDeleteCommentUseCase;
import com.fitset.admin.social.AdminDeleteFeedUseCase;
import com.fitset.admin.social.AdminGetLatestCommentsUseCase;
import com.fitset.admin.social.AdminGetLatestFeedsUseCase;
import com.fitset.admin.stats.AdminGetDashboardUseCase;
import com.fitset.admin.user.AdminGetUserUseCase;
import com.fitset.admin.user.AdminGetUsersUseCase;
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

@SpringBootTest(classes = FitsetAdminApplication.class)
@ExtendWith(RestDocumentationExtension.class)
public abstract class ApiDocumentTestSupport {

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
    protected AdminGetAppConfigUseCase adminGetAppConfigUseCase;
    @MockitoBean
    protected AdminUpdateAppConfigUseCase adminUpdateAppConfigUseCase;
    @MockitoBean
    protected AdminGetExercisesUseCase adminGetExercisesUseCase;
    @MockitoBean
    protected AdminGetExerciseUseCase adminGetExerciseUseCase;
    @MockitoBean
    protected AdminGetEquipmentsUseCase adminGetEquipmentsUseCase;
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
    protected AdminGetReportsUseCase adminGetReportsUseCase;
    @MockitoBean
    protected AdminUpdateReportUseCase adminUpdateReportUseCase;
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
    protected AdminGetUsersUseCase adminGetUsersUseCase;
    @MockitoBean
    protected AdminGetUserUseCase adminGetUserUseCase;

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

    protected ResultHandler document(String identifier, ResourceSnippetParameters parameters) {
        return MockMvcRestDocumentation.document(identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
