package com.fitset.core.domain.user.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.NotificationType;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserSettingTest {

    @Nested
    class 사용자는_소셜_푸시_알림을_종류별로_켜고_끈다 {

        @Test
        void 좋아요_알림은_피드_좋아요와_댓글_좋아요를_함께_결정한다() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.apply(true, false, true, true, 90);

            // then
            assertThat(setting.allowsPush(NotificationType.FEED_LIKE)).isFalse();
            assertThat(setting.allowsPush(NotificationType.COMMENT_LIKE)).isFalse();
            assertThat(setting.allowsPush(NotificationType.COMMENT)).isTrue();
            assertThat(setting.allowsPush(NotificationType.FOLLOW)).isTrue();
        }

        @Test
        void 댓글_알림은_댓글만_결정한다() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.apply(true, true, false, true, 90);

            // then
            assertThat(setting.allowsPush(NotificationType.COMMENT)).isFalse();
            assertThat(setting.allowsPush(NotificationType.FEED_LIKE)).isTrue();
            assertThat(setting.allowsPush(NotificationType.FOLLOW)).isTrue();
        }

        @Test
        void 팔로우_알림은_팔로우만_결정한다() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.apply(true, true, true, false, 90);

            // then
            assertThat(setting.allowsPush(NotificationType.FOLLOW)).isFalse();
            assertThat(setting.allowsPush(NotificationType.FEED_LIKE)).isTrue();
            assertThat(setting.allowsPush(NotificationType.COMMENT)).isTrue();
        }
    }

    @Nested
    class 기본_휴식_시간은_0초에서_600초_사이다 {

        @Test
        void 범위_안이면_바뀐다() {
            assertThatCode(() -> UserSetting.defaultOf(UUID.randomUUID()).apply(true, true, true, true, 600))
                    .doesNotThrowAnyException();
        }

        @Test
        void 범위_밖이면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> UserSetting.defaultOf(UUID.randomUUID()).apply(true, true, true, true, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> UserSetting.defaultOf(UUID.randomUUID()).apply(true, true, true, true, 601))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
