package com.fitset.domain.training.workout.service;

import static org.mockito.Mockito.verify;

import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("트레이닝 탈퇴 이벤트 서비스")
class WorkoutEventServiceTest {

    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock RoutineRepository routineRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks WorkoutEventService workoutEventService;

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("심박·운동 기록·루틴을 지우고 기록 변경 이벤트를 발행한다")
        void deletesTrainingDataAndPublishesChanged() {
            UUID userId = UUID.randomUUID();

            workoutEventService.deleteAllOf(new UserWithdrawnEvent(userId));

            verify(workoutHeartRateRepository).deleteAllByUserId(userId);
            verify(workoutRepository).deleteAllByUserId(userId);
            verify(routineRepository).deleteAllByUserId(userId);
            verify(eventPublisher).publishEvent(new WorkoutChangedEvent(userId));
        }
    }
}
