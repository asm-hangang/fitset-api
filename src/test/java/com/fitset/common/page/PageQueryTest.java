package com.fitset.common.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PageQueryTest {

    @Nested
    class 페이지_요청을_만든다 {

        @Test
        void 커서가_없으면_첫_페이지_요청이다() {
            // when
            PageQuery query = PageQuery.of(null, 20);

            // then
            assertThat(query.hasCursor()).isFalse();
        }

        @Test
        void 커서가_있으면_해독해_담는다() {
            // given
            Cursor cursor = new Cursor(Instant.parse("2026-07-03T09:00:00Z"), UUID.randomUUID());

            // when & then
            assertThat(PageQuery.of(cursor.encode(), 20).cursor()).isEqualTo(cursor);
        }

        @Test
        void limit_이_1보다_작으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(null, 0))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void limit_이_100을_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(null, 101))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
