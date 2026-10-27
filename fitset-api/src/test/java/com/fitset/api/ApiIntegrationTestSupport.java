package com.fitset.api;

import com.fitset.api.config.ReferenceDataEtagFilter;
import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import com.fitset.core.infra.jwt.JwtProvider;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(classes = FitsetApiApplication.class)
@Transactional
public abstract class ApiIntegrationTestSupport {

    @Autowired
    private WebApplicationContext context;

    // 통과형 필터라 공개 엔드포인트 테스트에 붙어도 응답이 달라지지 않는다. 401 은 인자 리졸버가 낸다.
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ReferenceDataEtagFilter referenceDataEtagFilter;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    protected EntityManager em;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter, referenceDataEtagFilter)
                .build();
    }

    protected String bearer(UUID userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    protected String adminBearer(UUID adminId) {
        return "Bearer " + jwtProvider.createAdminAccessToken(adminId);
    }
}
