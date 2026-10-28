package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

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
                new OAuthProperties.Apple("https://appleid.test/keys", List.of(), "https://appleid.test/token", "https://appleid.test/revoke", null, null, null));
        return new KakaoUnlinkClient(properties, builder.build(), environment);
    }

    @Nested
    class 탈퇴한_사용자의_카카오_연결을_끊는다 {

        @Test
        void 어드민_키와_카카오_회원번호로_연결_끊기를_요청한다() {
            // given
            server.expect(requestTo(UNLINK_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header(HttpHeaders.AUTHORIZATION, "KakaoAK admin-key"))
                    .andExpect(content().formDataContains(Map.of(
                            "target_id_type", "user_id",
                            "target_id", "123")))
                    .andRespond(withSuccess("{\"id\":123}", MediaType.APPLICATION_JSON));

            // when
            client("admin-key", new MockEnvironment()).unlink("123");

            // then
            server.verify();
        }

        @Test
        void 카카오가_실패로_답해도_예외를_던지지_않는다() {
            // given
            server.expect(requestTo(UNLINK_URI)).andRespond(withBadRequest());

            // when & then
            assertThatCode(() -> client("admin-key", new MockEnvironment()).unlink("123"))
                    .doesNotThrowAnyException();
        }

        @Test
        void 어드민_키가_없으면_요청하지_않는다() {
            // given
            server.expect(never(), requestTo(UNLINK_URI));

            // when
            client(" ", new MockEnvironment()).unlink("123");

            // then
            server.verify();
        }
    }

    @Nested
    class dev_prod_에서는_어드민_키_없이_기동할_수_없다 {

        @Test
        void 어드민_키가_비면_예외() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("dev");

            assertThatThrownBy(() -> client(null, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 admin-key 가 입력되지 않았습니다");
        }
    }
}
