package com.fitset.core.domain.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ImageTypeTest {

    @Nested
    class 썸네일은_webp_png_jpeg_만_받는다 {

        @ParameterizedTest
        @CsvSource({
                "image/webp, WEBP",
                "image/png, PNG",
                "image/jpeg, JPEG",
                "IMAGE/PNG, PNG"
        })
        void 콘텐츠_타입으로_이미지_종류를_정한다(String contentType, ImageType expected) {
            assertThat(ImageType.fromContentType(contentType)).isEqualTo(expected);
        }

        @Test
        void 다른_콘텐츠_타입이면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> ImageType.fromContentType("image/gif"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 콘텐츠_타입이_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> ImageType.fromContentType(null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
