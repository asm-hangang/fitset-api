package com.fitset.api.workout;

import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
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

    @Transactional
    public void execute(Input input) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(input.workoutId());
        workout.verifyOwner(input.loginUserId());

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(input.workoutId());
        feedRepository.findByWorkoutId(input.workoutId()).ifPresent(this::deleteFeed);
    }

    private void deleteFeed(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
    }
}
