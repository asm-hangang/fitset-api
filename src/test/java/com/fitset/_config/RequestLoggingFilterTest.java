package com.fitset._config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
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
    class API_요청과_응답을_한_줄로_남긴다 {

        @Test
        void 메서드_경로_상태_사용자_요청_응답_본문을_남긴다(CapturedOutput output) throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/workouts");
            request.setQueryString("dryRun=true");
            request.setContentType(MediaType.APPLICATION_JSON_VALUE);
            request.setContent("{\"memo\":\"bench\"}".getBytes(StandardCharsets.UTF_8));
            request.setAttribute(JwtAuthenticationFilter.USER_ID_ATTRIBUTE, userId);
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(request, response, (req, res) -> {
                ((HttpServletRequest) req).getInputStream().readAllBytes();
                ((jakarta.servlet.http.HttpServletResponse) res).setStatus(201);
                res.getWriter().write("{\"id\":\"w1\"}");
            });

            // then
            assertThat(output).contains(
                    "POST /api/v1/workouts?dryRun=true 201",
                    "userId=" + userId,
                    "request={\"memo\":\"bench\"}",
                    "response={\"id\":\"w1\"}");
        }

        @Test
        void 로그를_남긴_뒤에도_응답_본문은_클라이언트에_그대로_간다() throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/exercises");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(request, response, (req, res) -> res.getWriter().write("{\"items\":[]}"));

            // then
            assertThat(response.getContentAsString()).isEqualTo("{\"items\":[]}");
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
