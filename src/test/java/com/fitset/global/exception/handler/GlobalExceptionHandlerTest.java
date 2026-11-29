package com.fitset.global.exception.handler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.exception.code.ServerErrorCode;
import com.fitset.global.infra.slack.SlackErrorNotifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("전역 예외 처리기")
class GlobalExceptionHandlerTest {

    @Mock
    SlackErrorNotifier slackErrorNotifier;

    @InjectMocks
    GlobalExceptionHandler globalExceptionHandler;

    @Nested
    @DisplayName("슬랙으로 알릴 때")
    class NotifySlack {

        @Test
        @DisplayName("처리하지 못한 예외면 INTERNAL_ERROR 로 알린다")
        void notifiesInternalErrorWhenUnhandled() {
            // given
            IllegalStateException e = new IllegalStateException("boom");
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/workouts");

            // when
            globalExceptionHandler.handleUnexpected(e, request);

            // then
            verify(slackErrorNotifier).notify(eq(ServerErrorCode.INTERNAL_ERROR), eq(e), any());
        }

        @Test
        @DisplayName("클라이언트 오류면 알리지 않는다")
        void skipsClientError() {
            // when
            globalExceptionHandler.handleClientError(new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST));

            // then
            verifyNoInteractions(slackErrorNotifier);
        }
    }
}
