package com.fitset.core.user.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.core.user.service.OptionService;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("옵션 파사드")
class OptionFacadeTest {

    @Mock
    OptionService optionService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    OptionFacade optionFacade;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @Nested
    @DisplayName("기피 근육 목록을 조회할 때")
    class GetAvoidedMuscles {

        @Test
        @DisplayName("등록한 기피 근육이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoAvoidedMuscle() {
            given(optionService.getAvoidedMuscleIds(loginUserId)).willReturn(List.of());
            given(exerciseService.getMusclesByIds(List.of())).willReturn(List.of());

            AvoidedMuscleListResponse response = optionFacade.getAvoidedMuscles(loginUserId);

            assertThat(response.items()).isEmpty();
        }

        @Test
        @DisplayName("등록한 근육의 id 와 이름이 붙는다")
        void attachesMuscleIdAndName() {
            given(optionService.getAvoidedMuscleIds(loginUserId)).willReturn(List.of(chestId, tricepsId));
            given(exerciseService.getMusclesByIds(List.of(chestId, tricepsId)))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            AvoidedMuscleListResponse response = optionFacade.getAvoidedMuscles(loginUserId);

            assertThat(response.items())
                    .extracting(AvoidedMuscleListResponse.MuscleResponse::muscleId)
                    .containsExactly(chestId, tricepsId);
            assertThat(response.items())
                    .extracting(AvoidedMuscleListResponse.MuscleResponse::name)
                    .containsExactly("가슴", "삼두");
        }
    }

    @Nested
    @DisplayName("기피 근육을 통째로 바꿀 때")
    class UpdateAvoidedMuscles {

        @Test
        @DisplayName("존재하지 않는 근육이 섞여 있으면 MUSCLE_NOT_FOUND 예외가 발생하고 기존 목록을 건드리지 않는다")
        void muscleNotFoundAndUnchanged() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND))
                    .given(exerciseService)
                    .verifyAllMusclesExist(Set.of(chestId, tricepsId));

            assertThatThrownBy(() -> optionFacade.updateAvoidedMuscles(
                            loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(optionService, never()).replaceAvoidedMuscles(any(), any());
        }

        @Test
        @DisplayName("전부 존재하면 기피 근육을 교체한다")
        void replacesWhenAllExist() {
            UpdateAvoidedMusclesRequest request = new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId));

            optionFacade.updateAvoidedMuscles(loginUserId, request);

            verify(exerciseService).verifyAllMusclesExist(Set.of(chestId, tricepsId));
            verify(optionService).replaceAvoidedMuscles(loginUserId, request);
        }
    }
}
