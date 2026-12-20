package com.fitset.core.social.legacy.service;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedComments;
import com.fitset.core.social.dto.SharedWorkoutDetailResponse;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.WorkoutDetailService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.legacy.dto.WorkoutDetailResponse;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LegacyWorkoutFeedService {

    private final WorkoutDetailService workoutDetailService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;
    private final FeedLikeService feedLikeService;
    private final FeedReactionCountService feedReactionCountService;
    private final CommentService commentService;

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        SharedWorkoutDetailResponse detail = workoutDetailService.getSharedWorkoutDetail(loginUserId, workoutId);
        return WorkoutDetailResponse.of(detail.response(), feedOf(detail, loginUserId));
    }

    private WorkoutDetailResponse.@Nullable FeedResponse feedOf(SharedWorkoutDetailResponse detail, UUID loginUserId) {
        Feed feed = detail.shared().feed();
        if (feed == null) {
            return null;
        }

        List<FeedComment> comments = commentService.getVisibleComments(feed.getId(), loginUserId);
        Set<UUID> participantIds = new FeedComments(comments).participantIdsOf(feed);
        List<UserProfile> participants = profileService.getProfilesByUserIds(participantIds);
        Workout workout = detail.shared().workout();
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(workout.exerciseIds());
        long likeCount = feedReactionCountService.readAll(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeService.isLikedBy(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = comments.isEmpty()
                ? new CommentLikeCounts(List.of())
                : commentService.getCommentLikeCounts(feed.getId());
        List<UUID> likedCommentIds =
                comments.isEmpty() ? List.of() : commentService.getLikedCommentIds(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(
                feed,
                workout,
                detail.exerciseMuscles(),
                muscles,
                comments,
                participants,
                likeCount,
                likedByMe,
                commentLikeCounts,
                likedCommentIds);
    }
}
