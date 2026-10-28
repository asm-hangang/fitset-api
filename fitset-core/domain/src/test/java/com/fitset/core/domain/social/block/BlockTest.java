package com.fitset.core.domain.social.block;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BlockTest {

    @Nested
    class 사용자는_다른_사용자를_차단할_수_있다 {

        @Test
        void 다른_사용자면_차단이_만들어진다() {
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
        void 자기_자신이면_BLOCK_SELF_NOT_ALLOWED_예외() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> new Block(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
        }
    }
}
