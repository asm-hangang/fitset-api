package com.fitset.global.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("외부 호출 로깅 인터셉터")
class ClientLoggingInterceptorTest {

    private static final String USER_INFO_URI = "https://kapi.test/v2/user/me";

    @Nested
    @DisplayName("외부 공급자 호출을 남길 때")
    class LogCall {

        @Test
        @DisplayName("성공하면 메서드·주소·상태를 남긴다")
        void logsMethodUriAndStatusOnSuccess(CapturedOutput output) {
            // given
            RestClient.Builder builder = RestClient.builder().requestInterceptor(new ClientLoggingInterceptor());
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(USER_INFO_URI)).andRespond(withSuccess());

            // when
            builder.build().get().uri(USER_INFO_URI).retrieve().toBodilessEntity();

            // then
            assertThat(output).contains("client GET " + USER_INFO_URI + " 200");
        }

        @Test
        @DisplayName("공급자가 오류로 답해도 상태를 남긴다")
        void logsStatusOnProviderError(CapturedOutput output) {
            // given
            RestClient.Builder builder = RestClient.builder().requestInterceptor(new ClientLoggingInterceptor());
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(USER_INFO_URI)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

            // when
            builder.build().get().uri(USER_INFO_URI).exchange((request, response) -> null);

            // then
            assertThat(output).contains("client GET " + USER_INFO_URI + " 401");
        }
    }
}
