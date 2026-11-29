package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("프로필 사진 URL")
class ProfileImageUrlTest {

    @Nested
    @DisplayName("만들 때")
    class Create {

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(
                strings = {
                    "https://placehold.co/200x200?text=FitSet",
                    "https://k.kakaocdn.net/dn/abc/img_640x640.jpg",
                    "https://img1.kakaocdn.net/thumb/R640x640.q70/?fname=http://t1.kakaocdn.net/account_images/default_profile.jpeg",
                    "https://t1.kakaocdn.net/account_images/default_profile.jpeg"
                })
        @DisplayName("https 이고 허용 호스트면 그대로 만든다")
        void createdWhenAllowedHost(String value) {
            assertThat(new ProfileImageUrl(value).getValue()).isEqualTo(value);
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(
                strings = {
                    "http://placehold.co/200x200",
                    "https://evil.example.com/pixel.gif",
                    "https://placehold.co.evil.com/x.png",
                    "javascript:alert(1)",
                    "data:image/png;base64,AAAA",
                    "placehold.co/200x200",
                    "https://"
                })
        @DisplayName("https 가 아니거나 허용 호스트가 아니거나 URL 이 아니면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenNotAllowed(String value) {
            assertThatThrownBy(() -> new ProfileImageUrl(value))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("500자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenOverLength() {
            String url = "https://placehold.co/" + "a".repeat(480);

            assertThatThrownBy(() -> new ProfileImageUrl(url))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
