package com.fitset.unit.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseQueryServiceTest {

    private static final String SLUG = "barbell-bench-press";

    @Mock
    ExerciseRepository exerciseRepository;

    ExerciseQueryService service;

    @BeforeEach
    void setUp() {
        service = new ExerciseQueryService(exerciseRepository, new MediaUrlFactory("https://cdn.test"));
    }

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 등록된_종목을_미디어_URL과_함께_응답으로_변환한다() {
            // given
            given(exerciseRepository.findAllWithMusclesAndEquipment()).willReturn(List.of(ExerciseFixture.benchPress()));

            // when
            List<ExerciseResponse> items = service.getExercises();

            // then
            assertThat(items).hasSize(1);
            assertThat(items.getFirst().slug()).isEqualTo(SLUG);
            assertThat(items.getFirst().thumbnailUrl()).isEqualTo("https://cdn.test/thumbnails/" + SLUG + ".webp");
            assertThat(items.getFirst().equipment().name()).isEqualTo("바벨");
        }

        @Test
        void 등록된_종목이_없으면_빈_목록을_반환한다() {
            // given
            given(exerciseRepository.findAllWithMusclesAndEquipment()).willReturn(List.of());

            // when & then
            assertThat(service.getExercises()).isEmpty();
        }
    }

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getExercise(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 존재하는_종목이면_지시문과_미디어_URL을_담아_반환한다() {
            // given
            given(exerciseRepository.findById(any())).willReturn(Optional.of(ExerciseFixture.benchPress()));

            // when
            ExerciseDetailResponse response = service.getExercise(UUID.randomUUID());

            // then
            assertThat(response.slug()).isEqualTo(SLUG);
            assertThat(response.instructions()).hasSize(2);
            assertThat(response.videoUrl()).isEqualTo("https://cdn.test/videos/" + SLUG + ".mp4");
        }
    }

    @Nested
    class 다른_도메인이_종목_요약을_조회할_수_있다 {

        @Test
        void id_목록으로_찾으면_id를_키로_한_요약을_반환한다() {
            // given
            UUID exerciseId = UUID.randomUUID();
            given(exerciseRepository.findSummariesByIds(any())).willReturn(
                    List.of(new ExerciseSummary(exerciseId, SLUG, "바벨 벤치프레스", ExerciseType.WEIGHT_AND_REPS)));

            // when & then
            assertThat(service.getExerciseSummaries(List.of(exerciseId)))
                    .containsOnlyKeys(exerciseId)
                    .extractingByKey(exerciseId)
                    .extracting(ExerciseSummary::slug)
                    .isEqualTo(SLUG);
        }

        @Test
        void 존재하지_않는_id가_섞이면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseRepository.findSummariesByIds(any())).willReturn(List.of());

            // when & then
            assertThatThrownBy(() -> service.getExerciseSummaries(List.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        // 빈 IN 절로 쿼리가 나가지 않도록 끊는다.
        @Test
        void id_목록이_비면_조회하지_않고_빈_맵을_반환한다() {
            // when & then
            assertThat(service.getExerciseSummaries(List.of())).isEmpty();
            then(exerciseRepository).shouldHaveNoInteractions();
        }

        @Test
        void 슬러그로_찾으면_엔티티를_반환한다() {
            // given
            given(exerciseRepository.findBySlug(SLUG)).willReturn(Optional.of(ExerciseFixture.benchPress()));

            // when & then
            assertThat(service.getExerciseEntityBySlug(SLUG).getName()).isEqualTo("바벨 벤치프레스");
        }

        @Test
        void 존재하지_않는_슬러그면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseRepository.findBySlug("unknown")).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getExerciseEntityBySlug("unknown"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
