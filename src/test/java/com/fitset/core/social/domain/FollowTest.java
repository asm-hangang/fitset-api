package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("팔로우")
class FollowTest {

    @Nested
    @DisplayName("팔로우를 만들 때")
    class Create {

        @Test
        @DisplayName("다른 사용자면 팔로우가 만들어진다")
        void createdWhenOtherUser() {
            // given
            UUID followerId = UUID.randomUUID();
            UUID followeeId = UUID.randomUUID();

            // when
            Follow follow = new Follow(followerId, followeeId);

            // then
            assertThat(follow.getFollowerId()).isEqualTo(followerId);
            assertThat(follow.getFolloweeId()).isEqualTo(followeeId);
        }

        @Test
        @DisplayName("자기 자신이면 FOLLOW_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenSelf() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> new Follow(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
        }
    }
}
