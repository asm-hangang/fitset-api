package com.fitset.api.user.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateAvoidedMusclesUseCaseTest {

    @Mock UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks UpdateAvoidedMusclesUseCase updateAvoidedMusclesUseCase;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @SuppressWarnings("unchecked")
    private List<UserAvoidedMuscle> 저장된_기피_근육() {
        ArgumentCaptor<Iterable<UserAvoidedMuscle>> captor = ArgumentCaptor.forClass(Iterable.class);
        verify(userAvoidedMuscleRepository).saveAll(captor.capture());

        return (List<UserAvoidedMuscle>) captor.getValue();
    }

    @Nested
    class 사용자는_기피_근육을_통째로_바꿀_수_있다 {

        @Test
        void 존재하지_않는_근육이_섞여_있으면_MUSCLE_NOT_FOUND_예외이고_기존_목록을_건드리지_않는다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(1L);

            assertThatThrownBy(() -> updateAvoidedMusclesUseCase.execute(
                    new UpdateAvoidedMusclesUseCase.Input(loginUserId, List.of(chestId, tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(userAvoidedMuscleRepository, never()).deleteAllByUserId(any());
            verify(userAvoidedMuscleRepository, never()).saveAll(any());
        }

        @Test
        void 전부_존재하면_기존_목록을_지우고_새_목록을_저장한다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(2L);

            updateAvoidedMusclesUseCase.execute(
                    new UpdateAvoidedMusclesUseCase.Input(loginUserId, List.of(chestId, tricepsId)));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getMuscleId)
                    .containsExactlyInAnyOrder(chestId, tricepsId);
            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getUserId).containsOnly(loginUserId);
        }

        @Test
        void 같은_근육을_여러_번_보내도_한_번만_저장한다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            updateAvoidedMusclesUseCase.execute(
                    new UpdateAvoidedMusclesUseCase.Input(loginUserId, List.of(chestId, chestId)));

            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getMuscleId).containsExactly(chestId);
        }

        @Test
        void 빈_목록을_보내면_기존_목록만_지운다() {
            given(muscleCategoryRepository.countByIdIn(Set.of())).willReturn(0L);

            updateAvoidedMusclesUseCase.execute(new UpdateAvoidedMusclesUseCase.Input(loginUserId, List.of()));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(저장된_기피_근육()).isEmpty();
        }
    }
}
