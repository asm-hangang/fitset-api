package com.fitset.core.infra.jwt;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import java.time.Duration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TokenPropertiesTest {

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(30);

    @Nested
    class 토큰_만료_기간이_없거나_잘못되면_기동을_막는다 {

        @Test
        void 액세스_토큰_만료_기간이_없으면_예외() {
            assertThatThrownBy(() -> new TokenProperties(null, null, null, REFRESH_TTL))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("액세스 토큰 만료 기간이 입력되지 않았습니다");
        }

        @Test
        void 액세스_토큰_만료_기간이_양수가_아니면_예외() {
            assertThatThrownBy(() -> new TokenProperties(null, null, Duration.ZERO, REFRESH_TTL))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("액세스 토큰 만료 기간은 양수여야 합니다");
        }

        @Test
        void 리프레시_토큰_만료_기간이_없으면_예외() {
            assertThatThrownBy(() -> new TokenProperties(null, null, ACCESS_TTL, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("리프레시 토큰 만료 기간이 입력되지 않았습니다");
        }

        @Test
        void 리프레시_토큰_만료_기간이_양수가_아니면_예외() {
            assertThatThrownBy(() -> new TokenProperties(null, null, ACCESS_TTL, Duration.ofDays(-1)))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("리프레시 토큰 만료 기간은 양수여야 합니다");
        }
    }

    @Nested
    class 개인키는_주입하지_않아도_된다 {

        // 로컬·테스트는 미주입 시 RsaKeyProvider 가 기동 시 키페어를 만든다.
        @Test
        void 개인키와_keyId_가_없어도_기동한다() {
            assertThatCode(() -> new TokenProperties(null, null, ACCESS_TTL, REFRESH_TTL))
                    .doesNotThrowAnyException();
        }
    }
}
