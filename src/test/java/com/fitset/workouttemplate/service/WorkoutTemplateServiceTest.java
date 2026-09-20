package com.fitset.workouttemplate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.fixture.workouttemplate.WorkoutTemplateFixture;
import com.fitset.workouttemplate.component.WorkoutTemplateFinder;
import com.fitset.workouttemplate.component.WorkoutTemplateManager;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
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
    WorkoutTemplateFinder workoutTemplateFinder;

    @Mock
    WorkoutTemplateManager workoutTemplateManager;

    @Mock
    ExerciseValidator exerciseValidator;

    @InjectMocks
    WorkoutTemplateService service;

    private WorkoutTemplate 루틴(UUID ownerId) {
        return WorkoutTemplateFixture.workoutTemplateNamed(ownerId, WorkoutTemplateFixture.CHEST_TEMPLATE_NAME);
    }

    private NewWorkoutTemplate 커밋(UUID ownerId) {
        return WorkoutTemplateFixture.newWorkoutTemplate(
                ownerId, WorkoutTemplateFixture.CHEST_TEMPLATE_NAME, UUID.randomUUID());
    }

    @Nested
    class 사용자는_본인_루틴_목록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_그대로_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            PaginationResponse<WorkoutTemplate> found = new PaginationResponse<>(List.of(루틴(ownerId)), true);
            given(workoutTemplateFinder.findPageOwnedBy(eq(ownerId), any())).willReturn(found);

            // when
            PaginationResponse<WorkoutTemplateSummaryResponse> page =
                    service.getWorkoutTemplates(ownerId, 0, 20);

            // then
            assertThat(page.items()).hasSize(1);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 루틴이_없으면_빈_페이지를_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutTemplateFinder.findPageOwnedBy(eq(ownerId), any()))
                    .willReturn(new PaginationResponse<>(List.of(), false));

            // when
            PaginationResponse<WorkoutTemplateSummaryResponse> page =
                    service.getWorkoutTemplates(ownerId, 0, 20);

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.hasNext()).isFalse();
        }
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_루틴을_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = 루틴(ownerId);
            given(workoutTemplateFinder.read(any())).willReturn(workoutTemplate);

            // when & then
            assertThat(service.getWorkoutTemplate(ownerId, workoutTemplate.id())).isSameAs(workoutTemplate);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            WorkoutTemplate others = 루틴(UUID.randomUUID());
            given(workoutTemplateFinder.read(any())).willReturn(others);

            // when & then
            assertThatThrownBy(() -> service.getWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(workoutTemplateFinder.read(any()))
                    .willThrow(new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.getWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_루틴을_만들_수_있다 {

        @Test
        void 유효한_요청이면_저장하고_만들어진_식별자를_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            NewWorkoutTemplate newWorkoutTemplate = 커밋(ownerId);
            UUID created = UUID.randomUUID();
            given(workoutTemplateManager.save(newWorkoutTemplate)).willReturn(created);

            // when & then
            assertThat(service.createWorkoutTemplate(newWorkoutTemplate)).isEqualTo(created);
        }

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외이고_저장하지_않는다() {
            // given
            willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseValidator).verifyAllExist(any());

            // when & then
            assertThatThrownBy(() -> service.createWorkoutTemplate(커밋(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
            then(workoutTemplateManager).should(never()).save(any());
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 소유자가_요청하면_스냅샷을_통째로_교체한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = 루틴(ownerId);
            NewWorkoutTemplate newWorkoutTemplate = 커밋(ownerId);
            given(workoutTemplateFinder.read(any())).willReturn(workoutTemplate);

            // when
            service.updateWorkoutTemplate(ownerId, workoutTemplate.id(), newWorkoutTemplate);

            // then
            ArgumentCaptor<UUID> captor = ArgumentCaptor.forClass(UUID.class);
            then(workoutTemplateManager).should().update(captor.capture(), eq(newWorkoutTemplate));
            assertThat(captor.getValue()).isEqualTo(workoutTemplate.id());
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            WorkoutTemplate others = 루틴(UUID.randomUUID());
            given(workoutTemplateFinder.read(any())).willReturn(others);

            // when & then
            assertThatThrownBy(() -> service.updateWorkoutTemplate(
                    UUID.randomUUID(), UUID.randomUUID(), 커밋(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 소유자가_요청하면_루틴이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = 루틴(ownerId);
            given(workoutTemplateFinder.read(any())).willReturn(workoutTemplate);

            // when
            service.deleteWorkoutTemplate(ownerId, workoutTemplate.id());

            // then
            then(workoutTemplateManager).should().delete(workoutTemplate.id());
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            WorkoutTemplate others = 루틴(UUID.randomUUID());
            given(workoutTemplateFinder.read(any())).willReturn(others);

            // when & then
            assertThatThrownBy(() -> service.deleteWorkoutTemplate(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
            then(workoutTemplateManager).should(never()).delete(any());
        }
    }
}
