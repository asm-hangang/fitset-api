package com.fitset.api.user.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CreateBodyWeightHistoryUseCaseTest {

    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks CreateBodyWeightHistoryUseCase createBodyWeightHistoryUseCase;

    private final UUID loginUserId = UUID.randomUUID();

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
            CreateBodyWeightHistoryUseCase.Output output = createBodyWeightHistoryUseCase.execute(
                    new CreateBodyWeightHistoryUseCase.Input(
                            loginUserId, new BigDecimal("72.50"), BodyWeightHistoryFixture.MEASURED_AT));

            // then
            assertThat(output.bodyWeightHistoryId()).isEqualTo(bodyWeightHistoryId);
            ArgumentCaptor<BodyWeightHistory> captor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getWeight()).isEqualByComparingTo("72.50");
            assertThat(captor.getValue().getMeasuredAt()).isEqualTo(BodyWeightHistoryFixture.MEASURED_AT);
        }

        @Test
        void 체중이_0_이하면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            assertThatThrownBy(() -> createBodyWeightHistoryUseCase.execute(
                    new CreateBodyWeightHistoryUseCase.Input(
                            loginUserId, BigDecimal.ZERO, BodyWeightHistoryFixture.MEASURED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(bodyWeightHistoryRepository, never()).save(any());
        }
    }
}
