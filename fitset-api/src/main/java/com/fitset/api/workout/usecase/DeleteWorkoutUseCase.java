package com.fitset.api.workout.usecase;

import com.fitset.api.workout.service.WorkoutOwnershipService;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteWorkoutUseCase {

    private final WorkoutOwnershipService workoutOwnershipService;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final NotificationRepository notificationRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedRepository feedRepository;

    public record Input(
            UUID loginUserId,
            UUID workoutId
    ) {
    }

    public void execute(Input input) {
        Workout workout = workoutOwnershipService.getOwnedWorkout(input.loginUserId(), input.workoutId());

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(input.workoutId());
        feedRepository.findByWorkoutId(input.workoutId()).ifPresent(feed -> {
            notificationRepository.deleteAllByFeedId(feed.getId());
            feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
            feedCommentRepository.deleteAllByFeedId(feed.getId());
            feedLikeRepository.deleteAllByFeedId(feed.getId());
            feedRepository.delete(feed);
        });
    }
}
