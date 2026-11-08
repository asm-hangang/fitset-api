package com.fitset.global.infra.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("이미지 종류")
class ImageTypeTest {

    @Nested
    @DisplayName("콘텐츠 타입으로 정할 때")
    class FromContentType {

        @ParameterizedTest
        @CsvSource({
                "image/webp, WEBP",
                "image/png, PNG",
                "image/jpeg, JPEG",
                "IMAGE/PNG, PNG"
        })
        @DisplayName("콘텐츠 타입으로 이미지 종류를 정한다")
        void resolvesFromContentType(String contentType, ImageType expected) {
            assertThat(ImageType.fromContentType(contentType)).isEqualTo(expected);
        }

        @Test
        @DisplayName("다른 콘텐츠 타입이면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOtherContentType() {
            assertThatThrownBy(() -> ImageType.fromContentType("image/gif"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("콘텐츠 타입이 없으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNull() {
            assertThatThrownBy(() -> ImageType.fromContentType(null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
