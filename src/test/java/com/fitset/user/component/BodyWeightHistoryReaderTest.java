package com.fitset.user.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.util.List;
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
        void 존재하면_도메인으로_바꿔_반환한다() {
            // given
            given(bodyWeightHistoryRepository.findById(any(UUID.class))).willReturn(Optional.of(
                    BodyWeightHistoryFixture.bodyWeightHistoryEntity(
                            UUID.randomUUID(), "72.40", "2026-07-25T07:30:00Z")));

            // when & then
            assertThat(bodyWeightHistoryReader.read(UUID.randomUUID()).weight())
                    .isEqualByComparingTo(new BigDecimal("72.40"));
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

    @Nested
    class 본인_체중_기록을_모두_읽는다 {

        @Test
        void 리포지토리가_준_순서를_그대로_도메인으로_바꾼다() {
            // given
            UUID userId = UUID.randomUUID();
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(userId)).willReturn(List.of(
                    BodyWeightHistoryFixture.bodyWeightHistoryEntity(userId, "72.40", "2026-07-25T07:30:00Z"),
                    BodyWeightHistoryFixture.bodyWeightHistoryEntity(userId, "73.10", "2026-07-24T07:30:00Z")));

            // when & then
            assertThat(bodyWeightHistoryReader.readAllOwnedBy(userId))
                    .extracting(BodyWeightHistory::weight)
                    .containsExactly(new BigDecimal("72.40"), new BigDecimal("73.10"));
        }
    }
}
