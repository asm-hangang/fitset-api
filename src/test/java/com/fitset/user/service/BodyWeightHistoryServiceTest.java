package com.fitset.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.user.component.BodyWeightHistoryManager;
import com.fitset.user.component.BodyWeightHistoryReader;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.NewBodyWeightHistory;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BodyWeightHistoryServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    BodyWeightHistoryReader bodyWeightHistoryReader;

    @Mock
    BodyWeightHistoryManager bodyWeightHistoryManager;

    @InjectMocks
    BodyWeightHistoryService bodyWeightHistoryService;

    @Nested
    class 사용자는_체중을_기록할_수_있다 {

        @Test
        void 저장하고_만들어진_식별자를_돌려준다() {
            // given
            NewBodyWeightHistory newHistory = BodyWeightHistoryFixture.newBodyWeightHistory(USER_ID, "72.40");
            UUID created = UUID.randomUUID();
            given(bodyWeightHistoryManager.save(newHistory)).willReturn(created);

            // when & then
            assertThat(bodyWeightHistoryService.createBodyWeightHistory(newHistory)).isEqualTo(created);
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_조회할_수_있다 {

        @Test
        void 찾아온_기록을_그대로_돌려준다() {
            // given
            given(bodyWeightHistoryReader.readAllOwnedBy(USER_ID)).willReturn(List.of(
                    BodyWeightHistoryFixture.bodyWeightHistory(USER_ID, "72.40"),
                    BodyWeightHistoryFixture.bodyWeightHistory(USER_ID, "73.10")));

            // when
            List<BodyWeightHistory> histories = bodyWeightHistoryService.getBodyWeightHistories(USER_ID);

            // then
            assertThat(histories).hasSize(2);
            assertThat(histories.getFirst().weight()).isEqualByComparingTo(new BigDecimal("72.40"));
        }

        @Test
        void 기록이_없으면_빈_목록을_돌려준다() {
            // given
            given(bodyWeightHistoryReader.readAllOwnedBy(USER_ID)).willReturn(List.of());

            // when & then
            assertThat(bodyWeightHistoryService.getBodyWeightHistories(USER_ID)).isEmpty();
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_삭제할_수_있다 {

        @Test
        void 본인_기록이면_삭제한다() {
            // given
            BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(USER_ID, "72.40");
            given(bodyWeightHistoryReader.read(any(UUID.class))).willReturn(history);

            // when
            bodyWeightHistoryService.deleteBodyWeightHistory(USER_ID, history.id());

            // then
            then(bodyWeightHistoryManager).should().delete(history.id());
        }

        @Test
        void 타인의_기록이면_BODY_WEIGHT_LOG_FORBIDDEN_예외이고_지우지_않는다() {
            // given
            BodyWeightHistory others = BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "72.40");
            given(bodyWeightHistoryReader.read(any(UUID.class))).willReturn(others);

            // when & then
            assertThatThrownBy(() ->
                    bodyWeightHistoryService.deleteBodyWeightHistory(USER_ID, UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
            then(bodyWeightHistoryManager).should(never()).delete(any());
        }

        @Test
        void 없는_기록이면_BODY_WEIGHT_LOG_NOT_FOUND_예외() {
            // given
            given(bodyWeightHistoryReader.read(any(UUID.class)))
                    .willThrow(new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));

            // when & then
            assertThatThrownBy(() ->
                    bodyWeightHistoryService.deleteBodyWeightHistory(USER_ID, UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND);
        }
    }
}
