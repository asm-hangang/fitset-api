package com.fitset.unit.user.bodyweight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.bodyweight.BodyWeightLog;
import com.fitset.user.bodyweight.BodyWeightLogCreateRequest;
import com.fitset.user.bodyweight.BodyWeightLogResponse;
import com.fitset.user.bodyweight.BodyWeightLogRepository;
import com.fitset.user.bodyweight.BodyWeightLogService;
import java.math.BigDecimal;
import java.time.Instant;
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
class BodyWeightLogServiceTest {

    @Mock
    BodyWeightLogRepository bodyWeightLogRepository;

    @InjectMocks
    BodyWeightLogService bodyWeightLogService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    private static BodyWeightLog 기록(UUID userId, String weight) {
        return BodyWeightLog.create(userId, new BigDecimal(weight), MEASURED_AT);
    }

    @Nested
    class 사용자는_체중을_기록할_수_있다 {

        @Test
        void 유효한_요청이면_저장하고_응답을_반환한다() {
            // given
            given(bodyWeightLogRepository.save(any(BodyWeightLog.class))).willReturn(기록(USER_ID, "72.40"));

            // when
            BodyWeightLogResponse response = bodyWeightLogService.createLog(
                    USER_ID, new BodyWeightLogCreateRequest(new BigDecimal("72.40"), MEASURED_AT));

            // then
            assertThat(response.weightKg()).isEqualByComparingTo(new BigDecimal("72.40"));
            assertThat(response.measuredAt()).isEqualTo(MEASURED_AT);
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_조회할_수_있다 {

        @Test
        void 본인_기록을_측정일_최신순으로_반환한다() {
            // given
            given(bodyWeightLogRepository.findAllByUserIdOrderByMeasuredAtDesc(USER_ID))
                    .willReturn(List.of(기록(USER_ID, "72.40"), 기록(USER_ID, "73.10")));

            // when
            List<BodyWeightLogResponse> responses = bodyWeightLogService.getLogs(USER_ID);

            // then
            assertThat(responses).hasSize(2);
            assertThat(responses.getFirst().weightKg()).isEqualByComparingTo(new BigDecimal("72.40"));
        }

        @Test
        void 기록이_없으면_빈_목록을_반환한다() {
            // given
            given(bodyWeightLogRepository.findAllByUserIdOrderByMeasuredAtDesc(USER_ID)).willReturn(List.of());

            // when & then
            assertThat(bodyWeightLogService.getLogs(USER_ID)).isEmpty();
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_삭제할_수_있다 {

        @Test
        void 본인_기록이면_삭제한다() {
            // given
            BodyWeightLog log = 기록(USER_ID, "72.40");
            given(bodyWeightLogRepository.findById(any(UUID.class))).willReturn(Optional.of(log));

            // when
            bodyWeightLogService.deleteLog(USER_ID, UUID.randomUUID());

            // then
            then(bodyWeightLogRepository).should().delete(log);
        }

        @Test
        void 존재하지_않으면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            // given
            given(bodyWeightLogRepository.findById(any(UUID.class))).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> bodyWeightLogService.deleteLog(USER_ID, UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }

        @Test
        void 타인_기록이면_BODY_WEIGHT_LOG_FORBIDDEN_예외이고_삭제하지_않는다() {
            // given
            BodyWeightLog log = 기록(UUID.randomUUID(), "72.40");
            given(bodyWeightLogRepository.findById(any(UUID.class))).willReturn(Optional.of(log));

            // when & then
            assertThatThrownBy(() -> bodyWeightLogService.deleteLog(USER_ID, UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
            then(bodyWeightLogRepository).should(never()).delete(any(BodyWeightLog.class));
        }
    }
}
