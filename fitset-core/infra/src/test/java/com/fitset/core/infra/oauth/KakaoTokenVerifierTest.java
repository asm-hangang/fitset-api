package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetServerErrorException;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

class KakaoTokenVerifierTest {

    private static final String USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private KakaoTokenVerifier verifier() {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao(USER_INFO_URI, "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google("https://oauth2.test/certs", "fitset-client"),
                new OAuthProperties.Apple("https://appleid.test/keys", List.of(), "https://appleid.test/token", "https://appleid.test/revoke", null, null, null));
        return new KakaoTokenVerifier(properties, builder.build());
    }

    @Nested
    class 카카오_사용자_정보로_사용자를_알아낸다 {

        @Test
        void 이메일이_있으면_카카오_이메일을_쓴다() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withSuccess(
                    "{\"id\":123,\"kakao_account\":{\"email\":\"user@kakao.com\"}}", MediaType.APPLICATION_JSON));

            // when
            SocialIdentity identity = verifier().verify("token");

            // then
            assertThat(identity.providerUserId()).isEqualTo("123");
            assertThat(identity.email()).isEqualTo("user@kakao.com");
        }

        @Test
        void 이메일이_없으면_카카오_id로_만든_대체_이메일을_쓴다() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withSuccess(
                    "{\"id\":123,\"kakao_account\":{\"profile\":{\"nickname\":\"핏셋\"}}}", MediaType.APPLICATION_JSON));

            // when
            SocialIdentity identity = verifier().verify("token");

            // then
            assertThat(identity.email()).isEqualTo("kakao_123@fitset.invalid");
        }

        @Test
        void 카카오가_토큰을_거절하면_거절_응답을_원인으로_담는다() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withUnauthorizedRequest());

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .hasCauseInstanceOf(HttpClientErrorException.Unauthorized.class);
        }
    }

    @Nested
    class 카카오_서버_장애는_서버_오류로_알린다 {

        @Test
        void 카카오가_5xx로_응답하면_AUTH_PROVIDER_UNAVAILABLE_예외() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withServerError());

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetServerErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE);
        }

        @Test
        void 카카오_응답이_시간_초과되면_AUTH_PROVIDER_UNAVAILABLE_예외() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withException(new SocketTimeoutException()));

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetServerErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE);
        }
    }
}
