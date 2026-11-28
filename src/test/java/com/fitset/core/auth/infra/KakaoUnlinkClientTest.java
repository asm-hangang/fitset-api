package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.global.exception.FitsetInitializationException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("Kakao 연결 끊기 클라이언트")
class KakaoUnlinkClientTest {

    private static final String UNLINK_URI = "https://kapi.kakao.com/v1/user/unlink";

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private KakaoUnlinkClient client(String adminKey, MockEnvironment environment) {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao("https://kapi.kakao.com/v2/user/me", UNLINK_URI, adminKey),
                new OAuthProperties.Google("https://oauth2.test/certs", "fitset-client"),
                new OAuthProperties.Apple(
                        "https://appleid.test/keys",
                        List.of(),
                        "https://appleid.test/token",
                        "https://appleid.test/revoke",
                        null,
                        null,
                        null));
        return new KakaoUnlinkClient(properties, builder.build(), environment);
    }

    @Nested
    @DisplayName("카카오 연결을 끊을 때")
    class Unlink {

        @Test
        @DisplayName("어드민 키와 카카오 회원번호로 연결 끊기를 요청한다")
        void requestsUnlinkWithAdminKeyAndKakaoId() {
            // given
            server.expect(requestTo(UNLINK_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header(HttpHeaders.AUTHORIZATION, "KakaoAK admin-key"))
                    .andExpect(content()
                            .formDataContains(Map.of(
                                    "target_id_type", "user_id",
                                    "target_id", "123")))
                    .andRespond(withSuccess("{\"id\":123}", MediaType.APPLICATION_JSON));

            // when
            client("admin-key", new MockEnvironment()).unlink("123");

            // then
            server.verify();
        }

        @Test
        @DisplayName("카카오가 실패로 답해도 예외를 던지지 않는다")
        void doesNotThrowOnKakaoFailure() {
            // given
            server.expect(requestTo(UNLINK_URI)).andRespond(withBadRequest());

            // when & then
            assertThatCode(() -> client("admin-key", new MockEnvironment()).unlink("123"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("어드민 키가 없으면 요청하지 않는다")
        void skipsWithoutAdminKey() {
            // given
            server.expect(never(), requestTo(UNLINK_URI));

            // when
            client(" ", new MockEnvironment()).unlink("123");

            // then
            server.verify();
        }
    }

    @Nested
    @DisplayName("dev·prod 에서 기동할 때")
    class Startup {

        @Test
        @DisplayName("어드민 키가 비면 예외가 발생한다")
        void throwsWhenAdminKeyBlank() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("dev");

            assertThatThrownBy(() -> client(null, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 admin-key 가 입력되지 않았습니다");
        }
    }
}
