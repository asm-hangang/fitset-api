package com.fitset.unit.user.bodyweight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.bodyweight.BodyWeightLog;
import com.fitset.user.bodyweight.BodyWeightLogReader;
import com.fitset.user.bodyweight.BodyWeightLogRepository;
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
class BodyWeightLogReaderTest {

    @Mock
    BodyWeightLogRepository bodyWeightLogRepository;

    @InjectMocks
    BodyWeightLogReader bodyWeightLogReader;

    @Nested
    class 체중_기록을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            BodyWeightLog log = BodyWeightLog.create(
                    UUID.randomUUID(), new BigDecimal("72.40"), Instant.parse("2026-07-25T07:30:00Z"));
            given(bodyWeightLogRepository.findById(any(UUID.class))).willReturn(Optional.of(log));

            // when & then
            assertThat(bodyWeightLogReader.read(UUID.randomUUID())).isSameAs(log);
        }

        @Test
        void 존재하지_않으면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            // given
            given(bodyWeightLogRepository.findById(any(UUID.class))).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> bodyWeightLogReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }
    }
}
