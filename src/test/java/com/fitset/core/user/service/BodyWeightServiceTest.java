package com.fitset.core.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("체중 서비스")
class BodyWeightServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Spy
    Clock clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    BodyWeightService bodyWeightService;

    private final UUID loginUserId = UUID.randomUUID();

    private BodyWeightHistory historyOf(UUID id, String weight, String measuredAt) {
        BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(loginUserId, weight, measuredAt);
        ReflectionTestUtils.setField(history, "id", id);

        return history;
    }

    @Nested
    @DisplayName("체중을 기록할 때")
    class CreateBodyWeightHistory {

        @Test
        @DisplayName("기록을 저장하고 id 를 돌려준다")
        void savesAndReturnsId() {
            // given
            UUID bodyWeightHistoryId = UUID.randomUUID();
            given(bodyWeightHistoryRepository.save(any())).willAnswer(invocation -> {
                BodyWeightHistory history = invocation.getArgument(0);
                ReflectionTestUtils.setField(history, "id", bodyWeightHistoryId);
                return history;
            });

            // when
            CreateBodyWeightHistoryResponse response = bodyWeightService.createBodyWeightHistory(
                    loginUserId,
                    new CreateBodyWeightHistoryRequest(new BigDecimal("72.50"), BodyWeightHistoryFixture.MEASURED_AT));

            // then
            assertThat(response.bodyWeightHistoryId()).isEqualTo(bodyWeightHistoryId);
            ArgumentCaptor<BodyWeightHistory> captor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getWeight()).isEqualByComparingTo("72.50");
            assertThat(captor.getValue().getMeasuredAt()).isEqualTo(BodyWeightHistoryFixture.MEASURED_AT);
        }

        @Test
        @DisplayName("체중이 0 이하면 INVALID_REQUEST 예외가 발생하고 저장하지 않는다")
        void invalidRequestAndNotSavedWhenNotPositive() {
            assertThatThrownBy(() -> bodyWeightService.createBodyWeightHistory(
                            loginUserId,
                            new CreateBodyWeightHistoryRequest(BigDecimal.ZERO, BodyWeightHistoryFixture.MEASURED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(bodyWeightHistoryRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("체중 기록 목록을 조회할 때")
    class GetBodyWeightHistories {

        @Test
        @DisplayName("기록이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoHistory() {
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId))
                    .willReturn(List.of());

            BodyWeightHistoryListResponse response = bodyWeightService.getBodyWeightHistories(loginUserId);

            assertThat(response.items()).isEmpty();
        }

        @Test
        @DisplayName("조회된 차례대로 id·체중·측정일이 붙는다")
        void attachesIdWeightMeasuredAtInOrder() {
            // given
            UUID latestId = UUID.randomUUID();
            UUID olderId = UUID.randomUUID();
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId))
                    .willReturn(List.of(
                            historyOf(latestId, "72.50", "2026-07-25T07:30:00Z"),
                            historyOf(olderId, "73.00", "2026-07-18T07:30:00Z")));

            // when
            BodyWeightHistoryListResponse response = bodyWeightService.getBodyWeightHistories(loginUserId);

            // then
            assertThat(response.items())
                    .extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::id)
                    .containsExactly(latestId, olderId);
            assertThat(response.items())
                    .extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::weight)
                    .containsExactly(new BigDecimal("72.50"), new BigDecimal("73.00"));
            assertThat(response.items())
                    .extracting(BodyWeightHistoryListResponse.BodyWeightHistoryResponse::measuredAt)
                    .containsExactly(Instant.parse("2026-07-25T07:30:00Z"), Instant.parse("2026-07-18T07:30:00Z"));
        }
    }

    @Nested
    @DisplayName("체중 기록을 삭제할 때")
    class DeleteBodyWeightHistory {

        private final UUID stranger = UUID.randomUUID();
        private final UUID bodyWeightHistoryId = UUID.randomUUID();
        private final BodyWeightHistory history =
                BodyWeightHistoryFixture.bodyWeightHistory(loginUserId, "72.50", "2026-07-25T07:30:00Z");

        @Test
        @DisplayName("존재하지 않는 기록이면 BODY_WEIGHT_LOG_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> bodyWeightService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 BODY_WEIGHT_LOG_FORBIDDEN 예외가 발생하고 삭제하지 않는다")
        void forbiddenWhenNotOwnerAndNotDeleted() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            assertThatThrownBy(() -> bodyWeightService.deleteBodyWeightHistory(stranger, bodyWeightHistoryId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
            verify(bodyWeightHistoryRepository, never()).delete(any());
        }

        @Test
        @DisplayName("소유자가 요청하면 기록이 삭제된다")
        void deletesWhenOwner() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            bodyWeightService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId);

            verify(bodyWeightHistoryRepository).delete(history);
        }
    }
}
