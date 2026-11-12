package com.fitset.admin.controller;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.FitsetApplication;
import com.fitset.admin.service.AdminAccessLogService;
import com.fitset.admin.service.AdminAppConfigService;
import com.fitset.admin.service.AdminAppMetricsService;
import com.fitset.admin.service.AdminAuthService;
import com.fitset.admin.service.AdminExerciseService;
import com.fitset.admin.service.AdminReportService;
import com.fitset.admin.service.AdminContentService;
import com.fitset.admin.service.AdminDashboardService;
import com.fitset.admin.service.AdminMetricsService;
import com.fitset.admin.service.AdminUserService;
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
    protected AdminReportService adminReportService;
    @MockitoBean
    protected AdminContentService adminContentService;
    @MockitoBean
    protected AdminDashboardService adminDashboardService;
    @MockitoBean
    protected AdminMetricsService adminMetricsService;
    @MockitoBean
    protected AdminUserService adminUserService;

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
