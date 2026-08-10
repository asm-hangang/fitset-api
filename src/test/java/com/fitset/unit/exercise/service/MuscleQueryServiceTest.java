package com.fitset.unit.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.exercise.service.MuscleQueryService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MuscleQueryServiceTest {

    @Mock
    MuscleRepository muscleRepository;

    MuscleQueryService service;

    @Nested
    class 사용자는_근육_목록을_조회할_수_있다 {

        @Test
        void 등록된_근육을_썸네일_URL과_함께_응답으로_변환한다() {
            // given
            service = new MuscleQueryService(muscleRepository, new MediaUrlFactory("https://cdn.test"));
            given(muscleRepository.findAll())
                    .willReturn(List.of(Muscle.create("chest", "가슴"), Muscle.create("back", "등")));

            // when
            List<MuscleResponse> items = service.getMuscles();

            // then
            assertThat(items)
                    .extracting(MuscleResponse::name, MuscleResponse::thumbnailUrl)
                    .containsExactly(
                            tuple("가슴", "https://cdn.test/muscles/chest.webp"),
                            tuple("등", "https://cdn.test/muscles/back.webp"));
        }

        @Test
        void 등록된_근육이_없으면_빈_목록을_반환한다() {
            // given
            service = new MuscleQueryService(muscleRepository, new MediaUrlFactory("https://cdn.test"));
            given(muscleRepository.findAll()).willReturn(List.of());

            // when
            List<MuscleResponse> items = service.getMuscles();

            // then
            assertThat(items).isEmpty();
        }
    }

    @Nested
    class 다른_도메인이_근육_엔티티를_조회할_수_있다 {

        @Test
        void 요청한_id가_모두_있으면_엔티티를_반환한다() {
            // given
            service = new MuscleQueryService(muscleRepository, new MediaUrlFactory("https://cdn.test"));
            List<UUID> muscleIds = List.of(UUID.randomUUID(), UUID.randomUUID());
            given(muscleRepository.findAllByIdIn(muscleIds))
                    .willReturn(List.of(Muscle.create("chest", "가슴"), Muscle.create("back", "등")));

            // when
            List<Muscle> muscles = service.getMuscleEntities(muscleIds);

            // then
            assertThat(muscles).extracting(Muscle::getSlug).containsExactly("chest", "back");
        }

        @Test
        void 조회된_개수가_요청한_개수보다_적으면_MUSCLE_NOT_FOUND_예외() {
            // given
            service = new MuscleQueryService(muscleRepository, new MediaUrlFactory("https://cdn.test"));
            List<UUID> muscleIds = List.of(UUID.randomUUID(), UUID.randomUUID());
            given(muscleRepository.findAllByIdIn(muscleIds)).willReturn(List.of(Muscle.create("chest", "가슴")));

            // when & then
            assertThatThrownBy(() -> service.getMuscleEntities(muscleIds))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
