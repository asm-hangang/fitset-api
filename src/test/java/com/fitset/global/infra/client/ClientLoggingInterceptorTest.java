package com.fitset.global.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
class ClientLoggingInterceptorTest {

    private static final String USER_INFO_URI = "https://kapi.test/v2/user/me";

    @Nested
    class 외부_공급자_호출을_남긴다 {

        @Test
        void 성공하면_메서드_주소_상태를_남긴다(CapturedOutput output) {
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
        void 공급자가_오류로_답해도_상태를_남긴다(CapturedOutput output) {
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
