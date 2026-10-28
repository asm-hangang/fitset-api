package com.fitset.core.infra.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import com.fitset.core.infra.slack.SlackErrorNotifier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    SlackErrorNotifier slackErrorNotifier;

    @InjectMocks
    GlobalExceptionHandler globalExceptionHandler;

    @Nested
    class 서버_오류만_슬랙으로_알린다 {

        @Test
        void 처리하지_못한_예외면_INTERNAL_ERROR_로_알린다() {
            // given
            IllegalStateException e = new IllegalStateException("boom");
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/workouts");

            // when
            globalExceptionHandler.handleUnexpected(e, request);

            // then
            verify(slackErrorNotifier).notify(eq(ServerErrorCode.INTERNAL_ERROR), eq(e), any());
        }

        @Test
        void 클라이언트_오류면_알리지_않는다() {
            // when
            globalExceptionHandler.handleClientError(
                    new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST));

            // then
            verifyNoInteractions(slackErrorNotifier);
        }
    }
}
