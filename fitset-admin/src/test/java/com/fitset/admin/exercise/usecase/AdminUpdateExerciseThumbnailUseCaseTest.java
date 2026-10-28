package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.infra.media.MediaStorage;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUpdateExerciseThumbnailUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock MediaStorage mediaStorage;
    @InjectMocks AdminUpdateExerciseThumbnailUseCase adminUpdateExerciseThumbnailUseCase;

    @Nested
    class 관리자는_종목_썸네일을_교체할_수_있다 {

        @Test
        void thumbnails_디렉터리에_올려_행에_적고_이전_파일을_지운다() {
            UUID exerciseId = UUID.randomUUID();
            Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());
            byte[] image = {1};
            given(exerciseRepository.findById(exerciseId)).willReturn(Optional.of(bench));
            given(mediaStorage.upload("thumbnails", ImageType.JPEG, image)).willReturn("thumbnails/new.jpg");

            adminUpdateExerciseThumbnailUseCase.execute(
                    new AdminUpdateExerciseThumbnailUseCase.Input(exerciseId, "image/jpeg", image));

            assertThat(bench.getThumbnailKey()).isEqualTo("thumbnails/new.jpg");
            verify(exerciseRepository).save(bench);
            verify(mediaStorage).delete(ExerciseFixture.BENCH_PRESS_THUMBNAIL_KEY);
        }
    }
}
