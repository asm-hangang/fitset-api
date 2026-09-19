package com.fitset.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.equipment.EquipmentReader;
import com.fitset.exercise.equipment.domain.Equipment;
import com.fitset.exercise.muscle.MuscleReader;
import com.fitset.fixture.exercise.EquipmentFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceTest {

    private static final String THUMBNAIL_KEY = "thumbnails/barbell-bench-press.webp";
    private static final String VIDEO_KEY = "videos/barbell-bench-press.mp4";
    private static final String EQUIPMENT_THUMBNAIL_KEY = "equipments/barbell.webp";

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    MuscleReader muscleReader;

    @Mock
    EquipmentReader equipmentReader;

    ExerciseService service;

    @BeforeEach
    void setUp() {
        service = new ExerciseService(
                exerciseReader,
                muscleReader,
                equipmentReader,
                new SimilarExerciseFinder(),
                new MediaUrlFactory("https://cdn.test"));
    }

    private Map<UUID, Equipment> barbellById(UUID equipmentId) {
        return Map.of(equipmentId, EquipmentFixture.barbellWithId(equipmentId));
    }

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 등록된_종목을_미디어_URL과_함께_응답으로_변환한다() {
            // given
            UUID equipmentId = UUID.randomUUID();
            Map<UUID, Equipment> barbell = barbellById(equipmentId);
            given(exerciseReader.readAllWithMuscles()).willReturn(List.of(ExerciseFixture.benchPress(equipmentId)));
            given(equipmentReader.readAllByIds(any())).willReturn(barbell);

            // when
            List<ExerciseResponse> items = service.getExercises();

            // then
            assertThat(items).hasSize(1);
            assertThat(items.getFirst().thumbnailUrl()).isEqualTo("https://cdn.test/" + THUMBNAIL_KEY);
            assertThat(items.getFirst().equipment().name()).isEqualTo("바벨");
            assertThat(items.getFirst().equipment().thumbnailUrl())
                    .isEqualTo("https://cdn.test/" + EQUIPMENT_THUMBNAIL_KEY);
        }

        @Test
        void 등록된_종목이_없으면_빈_목록을_반환한다() {
            // given
            given(exerciseReader.readAllWithMuscles()).willReturn(List.of());

            // when & then
            assertThat(service.getExercises()).isEmpty();
        }
    }

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        @Test
        void 존재하는_종목이면_지시문과_미디어_URL을_담아_반환한다() {
            // given
            UUID equipmentId = UUID.randomUUID();
            Exercise benchPress = ExerciseFixture.benchPress(equipmentId);
            Equipment barbell = EquipmentFixture.barbellWithId(equipmentId);
            given(exerciseReader.read(any())).willReturn(benchPress);
            given(equipmentReader.read(any())).willReturn(barbell);

            // when
            ExerciseDetailResponse response = service.getExercise(UUID.randomUUID());

            // then
            assertThat(response.instructions()).hasSize(2);
            assertThat(response.videoUrl()).isEqualTo("https://cdn.test/" + VIDEO_KEY);
            assertThat(response.equipment().thumbnailUrl())
                    .isEqualTo("https://cdn.test/" + EQUIPMENT_THUMBNAIL_KEY);
        }
    }

    @Nested
    class 다른_도메인이_종목_실물을_붙인다 {

        @Test
        void 식별자_묶음으로_종목을_돌려준다() {
            // given
            UUID exerciseId = UUID.randomUUID();
            List<Exercise> exercises = ExerciseFixture.exercisesOf(List.of(exerciseId));
            given(exerciseReader.readAllByIds(any())).willReturn(exercises);

            // when & then
            assertThat(service.readExercises(Set.of(exerciseId))).isEqualTo(exercises);
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseReader.readAllByIds(any()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.readExercises(Set.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
