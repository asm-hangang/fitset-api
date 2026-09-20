package com.fitset._common.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ClientErrorCode;
import com.fitset._common.exception.ClientErrorException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PageQueryTest {

    @Nested
    class 페이지_요청을_만든다 {

        @Test
        void 페이지_번호와_개수를_그대로_담는다() {
            // when
            PageQuery query = PageQuery.of(2, 20);

            // then
            assertThat(query.toPageRequest().getPageNumber()).isEqualTo(2);
            assertThat(query.toPageRequest().getPageSize()).isEqualTo(20);
        }

        @Test
        void page_가_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(-1, 20))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void limit_이_1보다_작으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(0, 0))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void limit_이_100을_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(0, 101))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
