package com.fitset.core.domain.social.follow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FollowTest {

    @Nested
    class 사용자는_다른_사용자를_팔로우할_수_있다 {

        @Test
        void 다른_사용자면_팔로우가_만들어진다() {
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
        void 자기_자신이면_FOLLOW_SELF_NOT_ALLOWED_예외() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> new Follow(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
        }
    }
}
