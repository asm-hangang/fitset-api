package com.fitset.api.user.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GetBodyWeightHistoriesUseCaseTest {

    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks GetBodyWeightHistoriesUseCase getBodyWeightHistoriesUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    private BodyWeightHistory 기록(UUID id, String weight, String measuredAt) {
        BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(loginUserId, weight, measuredAt);
        ReflectionTestUtils.setField(history, "id", id);

        return history;
    }

    @Nested
    class 사용자는_체중_기록_목록을_조회할_수_있다 {

        @Test
        void 기록이_없으면_빈_목록이다() {
            given(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId)).willReturn(List.of());

            GetBodyWeightHistoriesUseCase.Output output =
                    getBodyWeightHistoriesUseCase.execute(new GetBodyWeightHistoriesUseCase.Input(loginUserId));

            assertThat(output.items()).isEmpty();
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
            GetBodyWeightHistoriesUseCase.Output output =
                    getBodyWeightHistoriesUseCase.execute(new GetBodyWeightHistoriesUseCase.Input(loginUserId));

            // then
            assertThat(output.items()).extracting(GetBodyWeightHistoriesUseCase.Output.BodyWeightHistory::id).containsExactly(latestId, olderId);
            assertThat(output.items()).extracting(GetBodyWeightHistoriesUseCase.Output.BodyWeightHistory::weight)
                    .containsExactly(new BigDecimal("72.50"), new BigDecimal("73.00"));
            assertThat(output.items()).extracting(GetBodyWeightHistoriesUseCase.Output.BodyWeightHistory::measuredAt)
                    .containsExactly(Instant.parse("2026-07-25T07:30:00Z"), Instant.parse("2026-07-18T07:30:00Z"));
        }
    }
}
