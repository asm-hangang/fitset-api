package com.fitset.core.app.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("앱 설정")
class AppConfigTest {

    private static final String CONSENT_VERSION = "2026-10-23";

    private static void update(String androidMinVersion, String iosMinVersion, String updateMessage) {
        AppConfig.initial().update(androidMinVersion, iosMinVersion, null, null, updateMessage, CONSENT_VERSION);
    }

    @Nested
    @DisplayName("최소 버전을 바꿀 때")
    class MinVersion {

        @Test
        @DisplayName("세 자리 숫자면 바뀐다")
        void updatesWhenThreeNumbers() {
            assertThatCode(() -> update("1.2.0", "10.0.3", "업데이트해 주세요")).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("두 자리거나 글자가 섞이면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenTwoPartsOrLetters() {
            assertThatThrownBy(() -> update("1.2", "1.2.0", "업데이트해 주세요"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> update("1.2.0", "v1.2.0", "업데이트해 주세요"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("안내 문구와 스토어 링크를 바꿀 때")
    class MessageAndStoreLinks {

        @Test
        @DisplayName("문구가 200자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenMessageOverTwoHundred() {
            assertThatThrownBy(() -> update("1.2.0", "1.2.0", "가".repeat(201)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("스토어 링크가 500자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenStoreLinkOverFiveHundred() {
            assertThatThrownBy(() -> AppConfig.initial()
                            .update("1.2.0", "1.2.0", "a".repeat(501), null, "업데이트해 주세요", CONSENT_VERSION))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("iOS 스토어 링크가 500자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenIosStoreLinkOverFiveHundred() {
            assertThatThrownBy(() -> AppConfig.initial()
                            .update("1.2.0", "1.2.0", null, "a".repeat(501), "업데이트해 주세요", CONSENT_VERSION))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("스토어 링크가 500자면 바뀐다")
        void updatesWhenStoreLinkFiveHundred() {
            assertThatCode(() -> AppConfig.initial()
                            .update("1.2.0", "1.2.0", "a".repeat(500), "a".repeat(500), "업데이트해 주세요", CONSENT_VERSION))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("스토어 링크는 비워도 된다")
        void allowsEmptyStoreLink() {
            assertThatCode(() -> update("1.2.0", "1.2.0", "업데이트해 주세요")).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("동의 화면 버전을 확인할 때")
    class ConsentVersion {

        @Test
        @DisplayName("처음엔 첫 동의 화면 버전이다")
        void startsWithFirstConsentVersion() {
            assertThat(AppConfig.initial().getConsentVersion()).isEqualTo(CONSENT_VERSION);
        }

        @Test
        @DisplayName("현재 버전이면 받는다")
        void passesWhenCurrentVersion() {
            assertThatCode(() -> AppConfig.initial().verifyCurrentConsentVersion(CONSENT_VERSION))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("다른 버전이면 CONSENT_VERSION_OUTDATED 예외가 발생한다")
        void consentVersionOutdatedWhenDifferent() {
            assertThatThrownBy(() -> AppConfig.initial().verifyCurrentConsentVersion("2026-01-01"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }

        @Test
        @DisplayName("바꾼 버전을 현재 버전으로 삼는다")
        void treatsUpdatedVersionAsCurrent() {
            AppConfig config = AppConfig.initial();
            config.update("1.2.0", "1.2.0", null, null, "업데이트해 주세요", "2026-11-01");

            assertThatCode(() -> config.verifyCurrentConsentVersion("2026-11-01"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("20자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverTwenty() {
            assertThatThrownBy(() -> updateConsentVersion("v".repeat(21)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        private void updateConsentVersion(String consentVersion) {
            AppConfig.initial().update("1.2.0", "1.2.0", null, null, "업데이트해 주세요", consentVersion);
        }
    }
}
