package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("차단")
class BlockTest {

    @Nested
    @DisplayName("차단을 만들 때")
    class Create {

        @Test
        @DisplayName("다른 사용자면 차단이 만들어진다")
        void createdWhenOtherUser() {
            // given
            UUID blockerId = UUID.randomUUID();
            UUID blockedId = UUID.randomUUID();

            // when
            Block block = new Block(blockerId, blockedId);

            // then
            assertThat(block.getBlockerId()).isEqualTo(blockerId);
            assertThat(block.getBlockedId()).isEqualTo(blockedId);
        }

        @Test
        @DisplayName("자기 자신이면 BLOCK_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenSelf() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> new Block(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
        }
    }

    @Nested
    @DisplayName("상대를 구할 때")
    class CounterpartOf {

        private final UUID blockerId = UUID.randomUUID();
        private final UUID blockedId = UUID.randomUUID();
        private final Block block = new Block(blockerId, blockedId);

        @Test
        @DisplayName("건 사람의 상대는 걸린 사람이다")
        void blockedIsCounterpartOfBlocker() {
            assertThat(block.counterpartOf(blockerId)).isEqualTo(blockedId);
        }

        @Test
        @DisplayName("걸린 사람의 상대는 건 사람이다")
        void blockerIsCounterpartOfBlocked() {
            assertThat(block.counterpartOf(blockedId)).isEqualTo(blockerId);
        }
    }
}
