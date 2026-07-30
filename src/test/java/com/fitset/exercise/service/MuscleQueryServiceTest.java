package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.MuscleListResponse;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MuscleQueryServiceTest {

    @Mock
    MuscleRepository muscleRepository;

    @InjectMocks
    MuscleQueryService muscleQueryService;

    @Nested
    class 사용자는_근육_목록을_조회할_수_있다 {

        @Test
        void 근육을_응답_DTO로_변환한다() {
            given(muscleRepository.findAll())
                    .willReturn(List.of(Muscle.create("가슴", "https://cdn/chest.webp")));

            MuscleListResponse response = muscleQueryService.getMuscles();

            assertThat(response.muscles()).hasSize(1);
            assertThat(response.muscles().get(0).name()).isEqualTo("가슴");
            assertThat(response.muscles().get(0).thumbnailUrl()).isEqualTo("https://cdn/chest.webp");
        }
    }
}
