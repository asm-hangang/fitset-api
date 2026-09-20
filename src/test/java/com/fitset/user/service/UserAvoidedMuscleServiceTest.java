package com.fitset.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.user.component.UserAvoidedMuscleReader;
import com.fitset.user.component.UserAvoidedMuscleWriter;
import com.fitset.user.dto.AvoidedMuscleResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserAvoidedMuscleServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CHEST_ID = UUID.randomUUID();

    @Mock
    UserAvoidedMuscleReader userAvoidedMuscleReader;

    @Mock
    UserAvoidedMuscleWriter userAvoidedMuscleWriter;

    @Mock
    MuscleRepository muscleRepository;

    @InjectMocks
    UserAvoidedMuscleService userAvoidedMuscleService;

    @Nested
    class 사용자는_기피_근육을_조회할_수_있다 {

        @Test
        void 설정한_근육_식별자를_돌려준다() {
            // given
            given(userAvoidedMuscleReader.readMuscleIdsOwnedBy(USER_ID)).willReturn(List.of(CHEST_ID));
            given(muscleRepository.findAllByIdIn(List.of(CHEST_ID)))
                    .willReturn(List.of(MuscleFixture.chestEntity(CHEST_ID)));

            // when & then
            assertThat(userAvoidedMuscleService.getAvoidedMuscles(USER_ID))
                    .extracting(AvoidedMuscleResponse::muscleId).containsExactly(CHEST_ID);
        }

        @Test
        void 설정이_없으면_빈_목록을_돌려준다() {
            // given
            given(userAvoidedMuscleReader.readMuscleIdsOwnedBy(USER_ID)).willReturn(List.of());
            given(muscleRepository.findAllByIdIn(List.of())).willReturn(List.of());

            // when & then
            assertThat(userAvoidedMuscleService.getAvoidedMuscles(USER_ID)).isEmpty();
        }
    }

    @Nested
    class 사용자는_기피_근육을_전체_교체할_수_있다 {

        @Test
        void 존재를_확인한_뒤_통째로_교체한다() {
            // given
            given(muscleRepository.countByIdIn(Set.of(CHEST_ID))).willReturn(1L);

            // when
            userAvoidedMuscleService.updateAvoidedMuscles(USER_ID, List.of(CHEST_ID));

            // then
            then(userAvoidedMuscleWriter).should().replaceAll(USER_ID, List.of(CHEST_ID));
        }

        @Test
        void 빈_목록이면_전체_해제한다() {
            // given
            given(muscleRepository.countByIdIn(Set.of())).willReturn(0L);

            // when
            userAvoidedMuscleService.updateAvoidedMuscles(USER_ID, List.of());

            // then
            then(userAvoidedMuscleWriter).should().replaceAll(USER_ID, List.of());
        }

        @Test
        void 없는_근육이면_MUSCLE_NOT_FOUND_예외이고_교체하지_않는다() {
            // given
            given(muscleRepository.countByIdIn(any())).willReturn(0L);

            // when & then
            assertThatThrownBy(() ->
                    userAvoidedMuscleService.updateAvoidedMuscles(USER_ID, List.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.MUSCLE_NOT_FOUND);
            then(userAvoidedMuscleWriter).shouldHaveNoInteractions();
        }
    }
}
