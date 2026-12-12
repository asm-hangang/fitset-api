package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.notification.domain.NotificationType;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 설정")
class UserSettingTest {

    @Nested
    @DisplayName("푸시 알림 허용을 볼 때")
    class AllowsPush {

        @Test
        @DisplayName("좋아요 알림은 피드 좋아요와 댓글 좋아요를 함께 결정한다")
        void likeSettingControlsFeedAndCommentLikes() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.updatePreferences(true, false, true, true, 90);

            // then
            assertThat(NotificationType.FEED_LIKE.isAllowedBy(setting)).isFalse();
            assertThat(NotificationType.COMMENT_LIKE.isAllowedBy(setting)).isFalse();
            assertThat(NotificationType.COMMENT.isAllowedBy(setting)).isTrue();
            assertThat(NotificationType.FOLLOW.isAllowedBy(setting)).isTrue();
        }

        @Test
        @DisplayName("댓글 알림은 댓글만 결정한다")
        void commentSettingControlsCommentOnly() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.updatePreferences(true, true, false, true, 90);

            // then
            assertThat(NotificationType.COMMENT.isAllowedBy(setting)).isFalse();
            assertThat(NotificationType.FEED_LIKE.isAllowedBy(setting)).isTrue();
            assertThat(NotificationType.FOLLOW.isAllowedBy(setting)).isTrue();
        }

        @Test
        @DisplayName("팔로우 알림은 팔로우만 결정한다")
        void followSettingControlsFollowOnly() {
            // given
            UserSetting setting = UserSetting.defaultOf(UUID.randomUUID());

            // when
            setting.updatePreferences(true, true, true, false, 90);

            // then
            assertThat(NotificationType.FOLLOW.isAllowedBy(setting)).isFalse();
            assertThat(NotificationType.FEED_LIKE.isAllowedBy(setting)).isTrue();
            assertThat(NotificationType.COMMENT.isAllowedBy(setting)).isTrue();
        }
    }

    @Nested
    @DisplayName("기본 휴식 시간을 바꿀 때")
    class UpdatePreferences {

        @Test
        @DisplayName("범위 안이면 바뀐다")
        void changesWhenInRange() {
            assertThatCode(() ->
                            UserSetting.defaultOf(UUID.randomUUID()).updatePreferences(true, true, true, true, 600))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("범위 밖이면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOutOfRange() {
            assertThatThrownBy(() ->
                            UserSetting.defaultOf(UUID.randomUUID()).updatePreferences(true, true, true, true, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() ->
                            UserSetting.defaultOf(UUID.randomUUID()).updatePreferences(true, true, true, true, 601))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
