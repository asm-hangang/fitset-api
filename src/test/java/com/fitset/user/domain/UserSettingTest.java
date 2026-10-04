package com.fitset.user.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.notification.domain.NotificationType;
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
            setting.apply(true, false, true, true, 90, false);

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
            setting.apply(true, true, false, true, 90, false);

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
            setting.apply(true, true, true, false, 90, false);

            // then
            assertThat(setting.allowsPush(NotificationType.FOLLOW)).isFalse();
            assertThat(setting.allowsPush(NotificationType.FEED_LIKE)).isTrue();
            assertThat(setting.allowsPush(NotificationType.COMMENT)).isTrue();
        }
    }
}
