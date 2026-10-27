package com.fitset.core.infra.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class RsaKeyProviderTest {

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(30);

    @Nested
    class dev_prod_에서는_개인키와_keyId_없이_기동할_수_없다 {

        @Test
        void 개인키가_비면_예외() {
            TokenProperties properties = new TokenProperties(null, "kid", ACCESS_TTL, REFRESH_TTL);

            assertThatThrownBy(() -> new RsaKeyProvider(properties, environment("dev")))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("JWT 개인키가 입력되지 않았습니다");
        }

        @Test
        void keyId_가_비면_예외() throws NoSuchAlgorithmException {
            TokenProperties properties = new TokenProperties(privateKeyPem(), " ", ACCESS_TTL, REFRESH_TTL);

            assertThatThrownBy(() -> new RsaKeyProvider(properties, environment("prod")))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("JWT keyId 가 입력되지 않았습니다");
        }

        @Test
        void 개인키와_keyId_가_있으면_주입한_키를_쓴다() throws NoSuchAlgorithmException {
            TokenProperties properties = new TokenProperties(privateKeyPem(), "kid", ACCESS_TTL, REFRESH_TTL);

            RsaKeyProvider provider = new RsaKeyProvider(properties, environment("prod"));

            assertThat(provider.keyId()).isEqualTo("kid");
        }
    }

    @Nested
    class 로컬_테스트는_개인키가_없으면_임시_키페어로_기동한다 {

        @Test
        void 개인키가_없어도_기동한다() {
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
        return Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
    }
}
