package com.fitset.api.user.body;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.user.body.dto.BodyWeightHistoryListResponse;
import com.fitset.api.user.body.dto.CreateBodyWeightHistoryRequest;
import com.fitset.api.user.body.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BodyWeightServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks BodyWeightService bodyWeightService;

    private final UUID loginUserId = UUID.randomUUID();

    private BodyWeightHistory 기록(UUID id, String weight, String measuredAt) {
        BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(loginUserId, weight, measuredAt);
        ReflectionTestUtils.setField(history, "id", id);

        return history;
    }

    @Nested
    class 사용자는_체중을_기록할_수_있다 {

        @Test
        void 기록을_저장하고_id_를_돌려준다() {
            // given
            UUID bodyWeightHistoryId = UUID.randomUUID();
            given(bodyWeightHistoryRepository.save(any())).willAnswer(invocation -> {
                BodyWeightHistory history = invocation.getArgument(0);
                ReflectionTestUtils.setField(history, "id", bodyWeightHistoryId);
                return history;
            });

            // when
            CreateBodyWeightHistoryResponse response = bodyWeightService.createBodyWeightHistory(
                    loginUserId, new CreateBodyWeightHistoryRequest(new BigDecimal("72.50"), BodyWeightHistoryFixture.MEASURED_AT));

            // then
            assertThat(response.bodyWeightHistoryId()).isEqualTo(bodyWeightHistoryId);
            ArgumentCaptor<BodyWeightHistory> captor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getWeight()).isEqualByComparingTo("72.50");
            assertThat(captor.getValue().getMeasuredAt()).isEqualTo(BodyWeightHistoryFixture.MEASURED_AT);
        }

        @Test
        void 체중이_0_이하면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            assertThatThrownBy(() -> bodyWeightService.createBodyWeightHistory(
                    loginUserId, new CreateBodyWeightHistoryRequest(BigDecimal.ZERO, BodyWeightHistoryFixture.MEASURED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(bodyWeightHistoryRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_체중_기록_목록을_조회할_수_있다 {

        @Test
        void 기록이_없으면_빈_목록이다() {
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId)).willReturn(List.of());

            BodyWeightHistoryListResponse response = bodyWeightService.getBodyWeightHistories(loginUserId);

            assertThat(response.items()).isEmpty();
        }

        @Test
        void 조회된_차례대로_id_체중_측정일이_붙는다() {
            // given
            UUID latestId = UUID.randomUUID();
            UUID olderId = UUID.randomUUID();
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId)).willReturn(List.of(
                    기록(latestId, "72.50", "2026-07-25T07:30:00Z"),
                    기록(olderId, "73.00", "2026-07-18T07:30:00Z")));

            // when
            BodyWeightHistoryListResponse response = bodyWeightService.getBodyWeightHistories(loginUserId);

            // then
            assertThat(response.items()).extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::id)
                    .containsExactly(latestId, olderId);
            assertThat(response.items()).extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::weight)
                    .containsExactly(new BigDecimal("72.50"), new BigDecimal("73.00"));
            assertThat(response.items()).extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::measuredAt)
                    .containsExactly(Instant.parse("2026-07-25T07:30:00Z"), Instant.parse("2026-07-18T07:30:00Z"));
        }
    }

    @Nested
    class 사용자는_자기_체중_기록을_삭제할_수_있다 {

        private final UUID stranger = UUID.randomUUID();
        private final UUID bodyWeightHistoryId = UUID.randomUUID();
        private final BodyWeightHistory history =
                BodyWeightHistoryFixture.bodyWeightHistory(loginUserId, "72.50", "2026-07-25T07:30:00Z");

        @Test
        void 존재하지_않는_기록이면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> bodyWeightService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_BODY_WEIGHT_LOG_FORBIDDEN_예외이고_삭제하지_않는다() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            assertThatThrownBy(() -> bodyWeightService.deleteBodyWeightHistory(stranger, bodyWeightHistoryId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
            verify(bodyWeightHistoryRepository, never()).delete(any());
        }

        @Test
        void 소유자가_요청하면_기록이_삭제된다() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            bodyWeightService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId);

            verify(bodyWeightHistoryRepository).delete(history);
        }
    }
}
