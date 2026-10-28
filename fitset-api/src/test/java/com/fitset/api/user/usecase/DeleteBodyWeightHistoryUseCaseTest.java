package com.fitset.api.user.usecase;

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
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteBodyWeightHistoryUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks DeleteBodyWeightHistoryUseCase deleteBodyWeightHistoryUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID bodyWeightHistoryId = UUID.randomUUID();
    private final BodyWeightHistory history =
            BodyWeightHistoryFixture.bodyWeightHistory(owner, "72.50", "2026-07-25T07:30:00Z");

    @Nested
    class 사용자는_자기_체중_기록을_삭제할_수_있다 {

        @Test
        void 존재하지_않는_기록이면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> deleteBodyWeightHistoryUseCase.execute(
                    new DeleteBodyWeightHistoryUseCase.Input(owner, bodyWeightHistoryId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_BODY_WEIGHT_LOG_FORBIDDEN_예외이고_삭제하지_않는다() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            assertThatThrownBy(() -> deleteBodyWeightHistoryUseCase.execute(
                    new DeleteBodyWeightHistoryUseCase.Input(stranger, bodyWeightHistoryId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
            verify(bodyWeightHistoryRepository, never()).delete(any());
        }

        @Test
        void 소유자가_요청하면_기록이_삭제된다() {
            given(bodyWeightHistoryRepository.findById(bodyWeightHistoryId)).willReturn(Optional.of(history));

            deleteBodyWeightHistoryUseCase.execute(new DeleteBodyWeightHistoryUseCase.Input(owner, bodyWeightHistoryId));

            verify(bodyWeightHistoryRepository).delete(history);
        }
    }
}
