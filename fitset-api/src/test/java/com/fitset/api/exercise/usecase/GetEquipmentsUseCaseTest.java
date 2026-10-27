package com.fitset.api.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.exercise.usecase.output.EquipmentOutput;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetEquipmentsUseCaseTest {

    @Mock
    EquipmentCategoryRepository equipmentCategoryRepository;

    GetEquipmentsUseCase getEquipmentsUseCase;

    @BeforeEach
    void setUp() {
        getEquipmentsUseCase = new GetEquipmentsUseCase(equipmentCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    class 사용자는_기구_목록을_조회할_수_있다 {

        @Test
        void 기구마다_CDN_주소가_붙은_썸네일로_나온다() {
            UUID barbellId = UUID.randomUUID();
            given(equipmentCategoryRepository.findAll())
                    .willReturn(List.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            GetEquipmentsUseCase.Output output = getEquipmentsUseCase.execute();

            assertThat(output.items()).hasSize(1);
            EquipmentOutput barbell = output.items().getFirst();
            assertThat(barbell.id()).isEqualTo(barbellId);
            assertThat(barbell.name()).isEqualTo(EquipmentCategoryFixture.BARBELL_NAME);
            assertThat(barbell.thumbnailUrl()).isEqualTo(EquipmentCategoryFixture.BARBELL_THUMBNAIL_URL);
        }

        @Test
        void 기구가_없으면_빈_목록이다() {
            given(equipmentCategoryRepository.findAll()).willReturn(List.of());

            assertThat(getEquipmentsUseCase.execute().items()).isEmpty();
        }
    }
}
