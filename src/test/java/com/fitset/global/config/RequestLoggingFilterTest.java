package com.fitset.global.config;

import com.fitset.global.security.JwtAuthenticationFilter;
import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("요청 로깅 필터")
class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Nested
    @DisplayName("API 요청을 남길 때")
    class LogRequest {

        @Test
        @DisplayName("메서드·경로·상태·소요시간·사용자만 한 줄로 남긴다")
        void logsMethodPathStatusElapsedAndUserOnly(CapturedOutput output) throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/workouts");
            request.setQueryString("dryRun=true");
            request.setAttribute(JwtAuthenticationFilter.USER_ID_ATTRIBUTE, userId);
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(201));

            // then
            assertThat(output).contains("POST /api/v1/workouts?dryRun=true 201", "ms userId=" + userId);
        }

        @Test
        @DisplayName("요청 본문과 응답 본문은 로그에 남기지 않는다")
        void omitsRequestAndResponseBody(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            request.setContentType(MediaType.APPLICATION_JSON_VALUE);
            request.setContent("{\"providerToken\":\"secret-social-token\"}".getBytes(StandardCharsets.UTF_8));
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(request, response, (req, res) -> {
                ((HttpServletRequest) req).getInputStream().readAllBytes();
                res.getWriter().write("{\"accessToken\":\"issued-jwt\"}");
            });

            // then
            assertThat(output).contains("POST /api/v1/auth/login 200");
            assertThat(output).doesNotContain("secret-social-token", "issued-jwt");
            assertThat(response.getContentAsString()).isEqualTo("{\"accessToken\":\"issued-jwt\"}");
        }

        @Test
        @DisplayName("v2 경로의 요청도 남긴다")
        void logsV2Path(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v2/workouts");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            });

            // then
            assertThat(output).contains("GET /api/v2/workouts 200");
        }

        @Test
        @DisplayName("API 경로가 아니면 남기지 않는다")
        void skipsNonApiPath(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health/liveness");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            });

            // then
            assertThat(output).doesNotContain("/actuator/health/liveness");
        }
    }
}
