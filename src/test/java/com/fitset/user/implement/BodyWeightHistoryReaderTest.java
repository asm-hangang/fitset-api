package com.fitset.user.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BodyWeightHistoryReaderTest {

    @Mock
    BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @InjectMocks
    BodyWeightHistoryReader bodyWeightHistoryReader;

    @Nested
    class 체중_기록을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            BodyWeightHistory log = BodyWeightHistory.create(
                    UUID.randomUUID(), new BigDecimal("72.40"), Instant.parse("2026-07-25T07:30:00Z"));
            given(bodyWeightHistoryRepository.findById(any(UUID.class))).willReturn(Optional.of(log));

            // when & then
            assertThat(bodyWeightHistoryReader.read(UUID.randomUUID())).isSameAs(log);
        }

        @Test
        void 존재하지_않으면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            // given
            given(bodyWeightHistoryRepository.findById(any(UUID.class))).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> bodyWeightHistoryReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }
    }
}
