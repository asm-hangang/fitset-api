package com.fitset.admin.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.auth.AdminAccessLogService;
import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
class AdminAccessLogInterceptorTest {

    @Mock AdminAccessLogService adminAccessLogService;
    @InjectMocks AdminAccessLogInterceptor interceptor;

    @Nested
    class 관리자_API_호출이_끝나면_접속기록을_남긴다 {

        @Test
        void 인증된_관리자의_호출은_쿼리와_접속_IP_까지_포함해_기록한다() {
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
        void 관리자_인증이_없는_호출은_기록하지_않는다() {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/users");

            // when
            interceptor.afterCompletion(request, new MockHttpServletResponse(), new Object(), null);

            // then
            verify(adminAccessLogService, never()).record(any(), any(), any(), anyInt(), any());
        }
    }
}
