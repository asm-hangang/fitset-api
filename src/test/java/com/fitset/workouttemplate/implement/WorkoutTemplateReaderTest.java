package com.fitset.workouttemplate.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.workouttemplate.WorkoutTemplateFixture;
import com.fitset.workouttemplate.WorkoutTemplateReader;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.WorkoutTemplateRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutTemplateReaderTest {

    @Mock
    WorkoutTemplateRepository workoutTemplateRepository;

    @InjectMocks
    WorkoutTemplateReader workoutTemplateReader;

    @Nested
    class 루틴을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            WorkoutTemplate workoutTemplate = WorkoutTemplateFixture.workoutTemplateNamed(UUID.randomUUID(), "가슴·삼두 루틴 A");
            given(workoutTemplateRepository.findById(any())).willReturn(Optional.of(workoutTemplate));

            // when & then
            assertThat(workoutTemplateReader.read(UUID.randomUUID())).isSameAs(workoutTemplate);
        }

        @Test
        void 존재하지_않으면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(workoutTemplateRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> workoutTemplateReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
