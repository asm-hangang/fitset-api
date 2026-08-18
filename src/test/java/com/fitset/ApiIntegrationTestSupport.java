package com.fitset;

import com.fitset.auth.controller.JwtAuthenticationFilter;
import com.fitset.auth.infra.AccessTokenProvider;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
public abstract class ApiIntegrationTestSupport {

    @Autowired
    private WebApplicationContext context;

    // 통과형 필터라 공개 엔드포인트 테스트에 붙어도 응답이 달라지지 않는다. 401 은 인자 리졸버가 낸다.
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private AccessTokenProvider accessTokenProvider;

    @Autowired
    protected EntityManager em;

    protected MockMvc mockMvc;

    @BeforeEach
    protected void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .build();
    }

    protected String bearer(UUID userId) {
        return "Bearer " + accessTokenProvider.createAccessToken(userId);
    }
}
