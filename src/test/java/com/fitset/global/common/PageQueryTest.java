package com.fitset.global.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("페이지 요청")
class PageQueryTest {

    @Nested
    @DisplayName("페이지 요청을 만들 때")
    class Of {

        @Test
        @DisplayName("페이지 번호와 개수를 그대로 담는다")
        void holdsPageAndLimit() {
            // when
            PageQuery query = PageQuery.of(2, 20);

            // then
            assertThat(query.toPageRequest().getPageNumber()).isEqualTo(2);
            assertThat(query.toPageRequest().getPageSize()).isEqualTo(20);
        }

        @Test
        @DisplayName("page 가 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenPageNegative() {
            assertThatThrownBy(() -> PageQuery.of(-1, 20))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("limit 이 1 보다 작으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitBelowOne() {
            assertThatThrownBy(() -> PageQuery.of(0, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("limit 이 100 을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitOverHundred() {
            assertThatThrownBy(() -> PageQuery.of(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
