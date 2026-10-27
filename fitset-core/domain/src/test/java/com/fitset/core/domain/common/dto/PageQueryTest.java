package com.fitset.core.domain.common.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void limit_이_1보다_작으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(0, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void limit_이_100을_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> PageQuery.of(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
