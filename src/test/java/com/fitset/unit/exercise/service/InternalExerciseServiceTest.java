package com.fitset.unit.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.dto.InternalExerciseResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.exercise.service.InternalExerciseService;
import com.fitset.fixture.exercise.EquipmentFixture;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 주동근·협응근 매핑은 {@code ExerciseMuscle} 이 단방향 소유 측이라 JPA 로드 없이는 채울 수 없다.
 * 해당 검증은 {@code InternalExerciseApiIntegrationTest} 가 담당한다.
 */
@ExtendWith(MockitoExtension.class)
class InternalExerciseServiceTest {

    private static final String SLUG = "barbell-bench-press";

    private static final UUID EQUIPMENT_ID = UUID.randomUUID();

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    MuscleRepository muscleRepository;

    @Mock
    EquipmentRepository equipmentRepository;

    InternalExerciseService service;

    @BeforeEach
    void setUp() {
        service = new InternalExerciseService(
                exerciseRepository, muscleRepository, equipmentRepository, new MediaUrlFactory("https://cdn.test"));
        Equipment barbell = EquipmentFixture.barbellWithId(EQUIPMENT_ID);
        lenient().when(equipmentRepository.findById(EQUIPMENT_ID)).thenReturn(Optional.of(barbell));
    }

    // 지시문은 저장 순서를 일부러 뒤집어 stepOrder 정렬이 실제로 도는지 본다.
    private static Exercise 벤치프레스() {
        return Exercise.create(
                "바벨 벤치프레스",
                SLUG,
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                EQUIPMENT_ID,
                List.of(new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다."), new Instruction(1, "벤치에 누워 바를 잡는다.")));
    }

    @Nested
    class AI_서버는_슬러그로_종목을_조회할_수_있다 {

        @Test
        void 존재하지_않는_슬러그면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseRepository.findBySlug("unknown")).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getExercise("unknown"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 미디어_URL은_베이스_URL과_슬러그로_조립한다() {
            // given
            given(exerciseRepository.findBySlug(SLUG)).willReturn(Optional.of(벤치프레스()));

            // when
            InternalExerciseResponse response = service.getExercise(SLUG);

            // then
            assertThat(response.thumbnailUrl()).isEqualTo("https://cdn.test/thumbnails/" + SLUG + ".webp");
            assertThat(response.videoUrl()).isEqualTo("https://cdn.test/videos/" + SLUG + ".mp4");
        }

        @Test
        void 장비는_슬러그로_평탄화해_내보낸다() {
            // given
            given(exerciseRepository.findBySlug(SLUG)).willReturn(Optional.of(벤치프레스()));

            // when
            InternalExerciseResponse response = service.getExercise(SLUG);

            // then
            assertThat(response.slug()).isEqualTo(SLUG);
            assertThat(response.equipment()).isEqualTo("barbell");
            assertThat(response.difficulty()).isEqualTo(Difficulty.INTERMEDIATE);
        }

        @Test
        void 지시문은_stepOrder_순서로_평탄화한다() {
            // given
            given(exerciseRepository.findBySlug(SLUG)).willReturn(Optional.of(벤치프레스()));

            // when
            InternalExerciseResponse response = service.getExercise(SLUG);

            // then
            assertThat(response.instructions())
                    .containsExactly("벤치에 누워 바를 잡는다.", "바를 가슴 중앙까지 내렸다가 밀어 올린다.");
        }
    }
}
