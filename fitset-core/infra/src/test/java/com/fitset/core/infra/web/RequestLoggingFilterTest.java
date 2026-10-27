package com.fitset.core.infra.web;

import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Nested
    class API_요청을_한_줄로_남기되_본문은_남기지_않는다 {

        @Test
        void 메서드_경로_상태_소요시간_사용자만_남긴다(CapturedOutput output) throws Exception {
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
        void 요청_본문과_응답_본문은_로그에_남기지_않는다(CapturedOutput output) throws Exception {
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
        void API_경로가_아니면_남기지_않는다(CapturedOutput output) throws Exception {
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
