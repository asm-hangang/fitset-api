package com.fitset.core.infra.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ConsentPropertiesTest {

    @Nested
    class 동의_화면_버전이_비면_기동을_막는다 {

        @Test
        void version_이_없으면_예외() {
            assertThatThrownBy(() -> new ConsentProperties(null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("동의 화면 version 이 입력되지 않았습니다");
        }

        @Test
        void version_이_공백이면_예외() {
            assertThatThrownBy(() -> new ConsentProperties(" "))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("동의 화면 version 이 입력되지 않았습니다");
        }
    }

    @Nested
    class 현재_버전인지_안다 {

        @Test
        void 같은_버전이면_참() {
            assertThat(new ConsentProperties("2026-10-23").isCurrent("2026-10-23")).isTrue();
        }

        @Test
        void 다른_버전이면_거짓() {
            assertThat(new ConsentProperties("2026-10-23").isCurrent("2026-01-01")).isFalse();
        }
    }
}
