package com.fitset.global.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.auth.service.AdminAccessLogService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 접속기록 인터셉터")
class AdminAccessLogInterceptorTest {

    @Mock AdminAccessLogService adminAccessLogService;
    @InjectMocks AdminAccessLogInterceptor interceptor;

    @Nested
    @DisplayName("관리자 API 호출이 끝날 때")
    class AfterCompletion {

        @Test
        @DisplayName("인증된 관리자의 호출은 쿼리와 접속 IP 까지 포함해 기록한다")
        void logsWithQueryAndIpWhenAuthenticated() {
            // given
            UUID adminId = UUID.randomUUID();
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/users");
            request.setQueryString("keyword=kim");
            request.setRemoteAddr("203.0.113.7");
            request.setAttribute(JwtAuthenticationFilter.ADMIN_ID_ATTRIBUTE, adminId);
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setStatus(200);

            // when
            interceptor.afterCompletion(request, response, new Object(), null);

            // then
            verify(adminAccessLogService).record(
                    adminId, "GET", "/api/v1/admin/users?keyword=kim", 200, "203.0.113.7");
        }

        @Test
        @DisplayName("관리자 인증이 없는 호출은 기록하지 않는다")
        void skipsWhenNotAuthenticated() {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/users");

            // when
            interceptor.afterCompletion(request, new MockHttpServletResponse(), new Object(), null);

            // then
            verify(adminAccessLogService, never()).record(any(), any(), any(), anyInt(), any());
        }
    }
}
