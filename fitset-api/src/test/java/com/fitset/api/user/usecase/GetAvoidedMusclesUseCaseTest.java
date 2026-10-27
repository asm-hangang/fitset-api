package com.fitset.api.user.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.user.usecase.output.AvoidedMuscleOutput;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.user.UserAvoidedMuscle;
import com.fitset.core.domain.user.repository.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetAvoidedMusclesUseCaseTest {

    @Mock UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks GetAvoidedMusclesUseCase getAvoidedMusclesUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_기피_근육_목록을_조회할_수_있다 {

        @Test
        void 등록한_기피_근육이_없으면_빈_목록이다() {
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId)).willReturn(List.of());
            given(muscleCategoryRepository.findAllByIdIn(List.of())).willReturn(List.of());

            GetAvoidedMusclesUseCase.Output output =
                    getAvoidedMusclesUseCase.execute(new GetAvoidedMusclesUseCase.Input(loginUserId));

            assertThat(output.items()).isEmpty();
        }

        @Test
        void 등록한_근육의_id_와_이름이_붙는다() {
            // given
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId)).willReturn(List.of(
                    new UserAvoidedMuscle(loginUserId, chestId), new UserAvoidedMuscle(loginUserId, tricepsId)));
            given(muscleCategoryRepository.findAllByIdIn(List.of(chestId, tricepsId))).willReturn(List.of(
                    MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            GetAvoidedMusclesUseCase.Output output =
                    getAvoidedMusclesUseCase.execute(new GetAvoidedMusclesUseCase.Input(loginUserId));

            // then
            assertThat(output.items()).extracting(AvoidedMuscleOutput::muscleId).containsExactly(chestId, tricepsId);
            assertThat(output.items()).extracting(AvoidedMuscleOutput::name).containsExactly("가슴", "삼두");
        }
    }
}
