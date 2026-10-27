package com.fitset.workout.usecase;

import com.fitset.social.repository.FeedRepository;
import com.fitset.social.service.FeedService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.service.WorkoutService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteWorkoutUseCase {

    private final WorkoutService workoutService;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final FeedRepository feedRepository;
    private final FeedService feedService;

    public record Input(
            UUID loginUserId,
            UUID workoutId
    ) {
    }

    public void execute(Input input) {
        Workout workout = workoutService.getWorkout(input.loginUserId(), input.workoutId());

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(input.workoutId());
        feedRepository.findByWorkoutId(input.workoutId()).ifPresent(feedService::deleteFeed);
    }
}
