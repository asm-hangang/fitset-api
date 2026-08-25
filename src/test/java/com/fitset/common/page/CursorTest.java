package com.fitset.common.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CursorTest {

    @Nested
    class 커서를_문자열로_주고받는다 {

        @Test
        void 인코딩한_커서를_다시_읽으면_같은_값이다() {
            // given
            Cursor cursor = new Cursor(Instant.parse("2026-07-03T09:00:00.123456Z"), UUID.randomUUID());

            // when & then
            assertThat(Cursor.decode(cursor.encode())).isEqualTo(cursor);
        }

        @Test
        void 형식이_어긋난_커서면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Cursor.decode("망가진커서"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
