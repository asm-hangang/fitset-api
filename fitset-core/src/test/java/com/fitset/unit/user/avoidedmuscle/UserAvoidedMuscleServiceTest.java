package com.fitset.unit.user.avoidedmuscle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.muscle.MuscleReader;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.user.avoidedmuscle.AvoidedMuscleReplaceRequest;
import com.fitset.user.avoidedmuscle.AvoidedMuscleResponse;
import com.fitset.user.avoidedmuscle.UserAvoidedMuscleReader;
import com.fitset.user.avoidedmuscle.UserAvoidedMuscleService;
import com.fitset.user.avoidedmuscle.UserAvoidedMuscleWriter;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserAvoidedMuscleServiceTest {

    @Mock
    UserAvoidedMuscleReader userAvoidedMuscleReader;

    @Mock
    UserAvoidedMuscleWriter userAvoidedMuscleWriter;

    @Mock
    MuscleReader muscleReader;

    @InjectMocks
    UserAvoidedMuscleService userAvoidedMuscleService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CHEST_ID = UUID.randomUUID();
    private static final UUID BACK_ID = UUID.randomUUID();

    @Nested
    class 사용자는_기피_근육을_조회할_수_있다 {

        @Test
        void 설정된_기피_근육을_반환한다() {
            // given
            given(userAvoidedMuscleReader.readMuscleIdsOwnedBy(USER_ID)).willReturn(List.of(CHEST_ID));
            given(muscleReader.readAllByIdsInOrder(List.of(CHEST_ID))).willReturn(List.of(MuscleFixture.chest()));

            // when
            List<AvoidedMuscleResponse> responses = userAvoidedMuscleService.getAvoidedMuscles(USER_ID);

            // then
            assertThat(responses).hasSize(1);
            assertThat(responses.getFirst().name()).isEqualTo("가슴");
        }

        @Test
        void 설정이_없으면_빈_목록을_반환한다() {
            // given
            given(userAvoidedMuscleReader.readMuscleIdsOwnedBy(USER_ID)).willReturn(List.of());
            given(muscleReader.readAllByIdsInOrder(List.of())).willReturn(List.of());

            // when & then
            assertThat(userAvoidedMuscleService.getAvoidedMuscles(USER_ID)).isEmpty();
        }
    }

    @Nested
    class 사용자는_기피_근육을_전체_교체할_수_있다 {

        @Test
        void 기존_설정을_삭제하고_요청받은_집합으로_교체한다() {
            // given
            given(muscleReader.readAllByIdsInOrder(List.of(CHEST_ID))).willReturn(List.of(MuscleFixture.chest()));

            // when
            List<AvoidedMuscleResponse> responses = userAvoidedMuscleService.replaceAvoidedMuscles(
                    USER_ID, new AvoidedMuscleReplaceRequest(List.of(CHEST_ID)));

            // then
            then(userAvoidedMuscleWriter).should().replaceAll(USER_ID, List.of(CHEST_ID));
            assertThat(responses).hasSize(1);
            assertThat(responses.getFirst().name()).isEqualTo("가슴");
        }

        @Test
        void 빈_배열이면_전체_해제하고_빈_목록을_반환한다() {
            // given
            given(muscleReader.readAllByIdsInOrder(List.of())).willReturn(List.of());

            // when
            List<AvoidedMuscleResponse> responses = userAvoidedMuscleService.replaceAvoidedMuscles(
                    USER_ID, new AvoidedMuscleReplaceRequest(List.of()));

            // then
            then(userAvoidedMuscleWriter).should().replaceAll(USER_ID, List.of());
            assertThat(responses).isEmpty();
        }

        @Test
        void 중복된_muscleId는_한_번만_반영한다() {
            // given
            given(muscleReader.readAllByIdsInOrder(List.of(CHEST_ID))).willReturn(List.of(MuscleFixture.chest()));

            // when
            List<AvoidedMuscleResponse> responses = userAvoidedMuscleService.replaceAvoidedMuscles(
                    USER_ID, new AvoidedMuscleReplaceRequest(List.of(CHEST_ID, CHEST_ID)));

            // then
            then(userAvoidedMuscleWriter).should().replaceAll(USER_ID, List.of(CHEST_ID));
            assertThat(responses).hasSize(1);
        }

        @Test
        void 존재하지_않는_muscleId가_섞이면_MUSCLE_NOT_FOUND_예외이고_교체하지_않는다() {
            // given
            willThrow(new BusinessException(ErrorCode.MUSCLE_NOT_FOUND))
                    .given(muscleReader).verifyAllExist(anyList());

            // when & then
            assertThatThrownBy(() -> userAvoidedMuscleService.replaceAvoidedMuscles(
                    USER_ID, new AvoidedMuscleReplaceRequest(List.of(CHEST_ID, BACK_ID))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.MUSCLE_NOT_FOUND);
            then(userAvoidedMuscleWriter).should(never()).replaceAll(any(UUID.class), anyList());
        }
    }
}
