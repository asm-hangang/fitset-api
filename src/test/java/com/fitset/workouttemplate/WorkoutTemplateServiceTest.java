package com.fitset.workouttemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.CursorSlice;
import com.fitset.exercise.ExerciseReader;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.workouttemplate.WorkoutTemplateFixture;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerSetRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutTemplateServiceTest {

    @Mock
    WorkoutTemplateReader workoutTemplateReader;

    @Mock
    WorkoutTemplateFinder workoutTemplateFinder;

    @Mock
    WorkoutTemplateRepository workoutTemplateRepository;

    @Mock
    ExerciseReader exerciseReader;

    @InjectMocks
    WorkoutTemplateService service;

    private WorkoutTemplateCommitRequest requestWith(UUID exerciseId) {
        return new WorkoutTemplateCommitRequest(
                "가슴·삼두 루틴 A",
                false,
                List.of(new InnerExerciseRequest(exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10,
                        null)))));
    }

    private void 종목_조회_스텁() {
        given(exerciseReader.readAllByIds(anyCollection()))
                .willAnswer(call -> ExerciseFixture.exerciseMapOf(call.getArgument(0)));
    }

    @Nested
    class 사용자는_본인_루틴_목록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_요약으로_바꿔_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutTemplateFinder.findPageOwnedBy(eq(ownerId), any()))
                    .willReturn(new CursorSlice<>(
                            List.of(WorkoutTemplateFixture.workoutTemplateNamed(ownerId, "가슴·삼두 루틴 A"),
                                    WorkoutTemplateFixture.workoutTemplateNamed(ownerId, "등 루틴 B")),
                            true,
                            "다음커서"));

            // when
            CursorSlice<WorkoutTemplateSummaryResponse> page = service.getWorkoutTemplates(ownerId, null, 20);

            // then
            assertThat(page.items()).extracting(WorkoutTemplateSummaryResponse::name)
                    .containsExactly("가슴·삼두 루틴 A", "등 루틴 B");
            assertThat(page.hasNext()).isTrue();
            assertThat(page.lastCursor()).isEqualTo("다음커서");
        }

        @Test
        void 루틴이_없으면_빈_페이지를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutTemplateFinder.findPageOwnedBy(eq(ownerId), any()))
                    .willReturn(new CursorSlice<>(List.of(), false, null));

            // when
            CursorSlice<WorkoutTemplateSummaryResponse> page = service.getWorkoutTemplates(ownerId, null, 20);

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.hasNext()).isFalse();
        }
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_종목과_세트를_담아_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = WorkoutTemplate.create(ownerId, "가슴·삼두 루틴 A", false);
            workoutTemplate.addExercise(UUID.randomUUID()).addSet(new BigDecimal("60.00"), 10, 0);
            given(workoutTemplateReader.read(any())).willReturn(workoutTemplate);
            종목_조회_스텁();

            // when
            WorkoutTemplateDetailResponse response = service.getWorkoutTemplate(ownerId, UUID.randomUUID());

            // then
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises()).hasSize(1);
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(workoutTemplateReader.read(any())).willReturn(WorkoutTemplateFixture.workoutTemplateNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() -> service.getWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_루틴을_커밋할_수_있다 {

        @Test
        void 존재하지_않는_exerciseId면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseReader.readAllByIds(anyCollection()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.createWorkoutTemplate(UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 유효한_요청이면_로그인_사용자를_소유자로_저장하고_상세를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            WorkoutTemplateDetailResponse response = service.createWorkoutTemplate(ownerId, requestWith(UUID.randomUUID()));

            // then
            ArgumentCaptor<WorkoutTemplate> captor = ArgumentCaptor.forClass(WorkoutTemplate.class);
            then(workoutTemplateRepository).should().save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(ownerId);
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises()).hasSize(1);
        }

        @Test
        void isAiGenerated가_null이면_false로_저장한다() {
            // given
            종목_조회_스텁();
            WorkoutTemplateCommitRequest request = new WorkoutTemplateCommitRequest("가슴·삼두 루틴 A", null,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));

            // when
            WorkoutTemplateDetailResponse response = service.createWorkoutTemplate(UUID.randomUUID(), request);

            // then
            assertThat(response.isAiGenerated()).isFalse();
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(workoutTemplateReader.read(any())).willReturn(WorkoutTemplateFixture.workoutTemplateNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() ->
                    service.replaceWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_스냅샷을_통째로_교체한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = WorkoutTemplate.create(ownerId, "예전 루틴", false);
            WorkoutExerciseTemplate previous = workoutTemplate.addExercise(UUID.randomUUID());
            previous.addSet(new BigDecimal("40.00"), 8, 0);
            previous.addSet(new BigDecimal("40.00"), 8, 0);
            given(workoutTemplateReader.read(any())).willReturn(workoutTemplate);
            종목_조회_스텁();

            // when
            WorkoutTemplateDetailResponse response =
                    service.replaceWorkoutTemplate(ownerId, UUID.randomUUID(), requestWith(UUID.randomUUID()));

            // then
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
            then(workoutTemplateRepository).should().flush();
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(workoutTemplateReader.read(any())).willReturn(WorkoutTemplateFixture.workoutTemplateNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() -> service.deleteWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_루틴이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = WorkoutTemplateFixture.workoutTemplateNamed(ownerId, "가슴·삼두 루틴 A");
            given(workoutTemplateReader.read(any())).willReturn(workoutTemplate);

            // when
            service.deleteWorkoutTemplate(ownerId, UUID.randomUUID());

            // then
            then(workoutTemplateRepository).should().delete(workoutTemplate);
        }
    }

    @Nested
    class 세트_계획값은_종목_타입과_무관하게_0_이상이면_된다 {

        @Test
        void 보내지_않은_계획값은_0으로_채운다() {
            // given
            종목_조회_스텁();
            WorkoutTemplateCommitRequest request = new WorkoutTemplateCommitRequest("루틴", false,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(null, null, null)))));

            // when
            service.createWorkoutTemplate(UUID.randomUUID(), request);

            // then
            ArgumentCaptor<WorkoutTemplate> captor = ArgumentCaptor.forClass(WorkoutTemplate.class);
            then(workoutTemplateRepository).should().save(captor.capture());
            WorkoutExerciseSetTemplate stored = captor.getValue().getExercises().getFirst().getSets().getFirst();
            assertThat(stored.getDefaultWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(stored.getTargetReps()).isZero();
            assertThat(stored.getTargetDuration()).isZero();
        }

        @Test
        void 종목_타입에_맞지_않는_계획값만_보내도_통과한다() {
            // given
            종목_조회_스텁();
            WorkoutTemplateCommitRequest request = new WorkoutTemplateCommitRequest("루틴", false,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(null, 15, null)))));

            // when & then
            assertThatCode(() -> service.createWorkoutTemplate(UUID.randomUUID(), request))
                    .doesNotThrowAnyException();
        }
    }
}
