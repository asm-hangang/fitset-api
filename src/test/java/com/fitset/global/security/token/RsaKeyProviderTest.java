package com.fitset.global.security.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetInitializationException;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

@DisplayName("RSA 키 제공자")
class RsaKeyProviderTest {

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(30);

    @Nested
    @DisplayName("dev·prod 에서 기동할 때")
    class Startup {

        @Test
        @DisplayName("개인키가 비면 예외가 발생한다")
        void throwsWhenPrivateKeyBlank() {
            TokenProperties properties = new TokenProperties(null, "kid", ACCESS_TTL, REFRESH_TTL);

            assertThatThrownBy(() -> new RsaKeyProvider(properties, environment("dev")))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("JWT 개인키가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("keyId 가 비면 예외가 발생한다")
        void throwsWhenKeyIdBlank() throws NoSuchAlgorithmException {
            TokenProperties properties = new TokenProperties(privateKeyPem(), " ", ACCESS_TTL, REFRESH_TTL);

            assertThatThrownBy(() -> new RsaKeyProvider(properties, environment("prod")))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("JWT keyId 가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("개인키와 keyId 가 있으면 주입한 키를 쓴다")
        void usesInjectedKeyWhenPresent() throws NoSuchAlgorithmException {
            TokenProperties properties = new TokenProperties(privateKeyPem(), "kid", ACCESS_TTL, REFRESH_TTL);

            RsaKeyProvider provider = new RsaKeyProvider(properties, environment("prod"));

            assertThat(provider.keyId()).isEqualTo("kid");
        }
    }

    @Nested
    @DisplayName("local·test 에서 기동할 때")
    class LocalStartup {

        @Test
        @DisplayName("개인키가 없어도 임시 키페어로 기동한다")
        void startsWithEphemeralKeyPairWithoutPrivateKey() {
            TokenProperties properties = new TokenProperties(null, null, ACCESS_TTL, REFRESH_TTL);

            RsaKeyProvider provider = new RsaKeyProvider(properties, environment("local"));

            assertThat(provider.keyId()).isEqualTo("ephemeral");
        }
    }

    private static MockEnvironment environment(String profile) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return environment;
    }

    private static String privateKeyPem() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return Base64.getEncoder()
                .encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
    }
}
