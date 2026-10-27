package com.fitset.core.domain.appconfig;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AppConfigTest {

    private static void 바꾼다(String androidMinVersion, String iosMinVersion, String updateMessage) {
        AppConfig.initial().update(androidMinVersion, iosMinVersion, null, null, updateMessage);
    }

    @Nested
    class 최소_버전은_major_minor_patch_로_적는다 {

        @Test
        void 세_자리_숫자면_바뀐다() {
            assertThatCode(() -> 바꾼다("1.2.0", "10.0.3", "업데이트해 주세요")).doesNotThrowAnyException();
        }

        @Test
        void 두_자리거나_글자가_섞이면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 바꾼다("1.2", "1.2.0", "업데이트해 주세요"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> 바꾼다("1.2.0", "v1.2.0", "업데이트해 주세요"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 안내_문구는_200자_이하고_스토어_링크는_500자_이하다 {

        @Test
        void 문구가_이백자를_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 바꾼다("1.2.0", "1.2.0", "가".repeat(201)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 스토어_링크가_오백자를_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> AppConfig.initial().update("1.2.0", "1.2.0", "a".repeat(501), null, "업데이트해 주세요"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 스토어_링크는_비워도_된다() {
            assertThatCode(() -> 바꾼다("1.2.0", "1.2.0", "업데이트해 주세요")).doesNotThrowAnyException();
        }
    }
}
