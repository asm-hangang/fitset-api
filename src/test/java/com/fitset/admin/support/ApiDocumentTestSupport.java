package com.fitset.admin.support;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.FitsetApplication;
import com.fitset.admin.app.service.AdminAppConfigService;
import com.fitset.admin.auth.service.AdminAccessLogService;
import com.fitset.admin.auth.service.AdminAuthService;
import com.fitset.admin.exercise.service.AdminExerciseService;
import com.fitset.admin.metrics.facade.AdminDashboardFacade;
import com.fitset.admin.metrics.facade.AdminMetricsFacade;
import com.fitset.admin.metrics.service.AdminAppMetricsService;
import com.fitset.admin.report.facade.AdminReportFacade;
import com.fitset.admin.report.service.AdminReportService;
import com.fitset.admin.social.facade.AdminContentFacade;
import com.fitset.admin.social.service.AdminFanOutDeadLetterService;
import com.fitset.admin.user.facade.AdminUserFacade;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.web.JwtAuthenticationFilter;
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
    protected AdminAccessLogService adminAccessLogService;

    @MockitoBean
    protected AdminAppConfigService adminAppConfigService;

    @MockitoBean
    protected AdminAppMetricsService adminAppMetricsService;

    @MockitoBean
    protected AdminExerciseService adminExerciseService;

    @MockitoBean
    protected AdminReportFacade adminReportFacade;

    @MockitoBean
    protected AdminReportService adminReportService;

    @MockitoBean
    protected AdminContentFacade adminContentFacade;

    @MockitoBean
    protected AdminFanOutDeadLetterService adminFanOutDeadLetterService;

    @MockitoBean
    protected AdminDashboardFacade adminDashboardFacade;

    @MockitoBean
    protected AdminMetricsFacade adminMetricsFacade;

    @MockitoBean
    protected AdminUserFacade adminUserFacade;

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
        return MockMvcRestDocumentation.document(
                identifier,
                preprocessRequest(prettyPrint()),
                preprocessResponse(prettyPrint()),
                ResourceDocumentation.resource(parameters));
    }
}
