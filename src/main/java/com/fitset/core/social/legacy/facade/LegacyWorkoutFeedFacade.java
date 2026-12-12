package com.fitset.core.social.legacy.facade;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedComments;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.facade.WorkoutFacade.WorkoutDetail;
import com.fitset.core.training.legacy.dto.WorkoutDetailResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LegacyWorkoutFeedFacade {

    private final WorkoutService workoutService;
    private final FeedService feedService;
    private final BodyWeightService bodyWeightService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;
    private final FeedLikeService feedLikeService;
    private final FeedReactionCountService feedReactionCountService;
    private final CommentService commentService;

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        return workoutService.createWorkout(loginUserId, request);
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        WorkoutDetail detail = WorkoutDetail.load(
                workoutService, exerciseService, bodyWeightService, feedService, loginUserId, workoutId);
        SharedWorkout shared = detail.shared();
        return WorkoutDetailResponse.of(detail.response(), feedOf(shared.feed(), shared.workout(), loginUserId));
    }

    private WorkoutDetailResponse.@Nullable FeedResponse feedOf(
            @Nullable Feed feed, Workout workout, UUID loginUserId) {
        if (feed == null) {
            return null;
        }

        List<FeedComment> comments = commentService.getVisibleComments(feed.getId(), loginUserId);
        Set<UUID> participantIds = new FeedComments(comments).participantIdsOf(feed);
        List<UserProfile> participants = profileService.getProfilesByUserIds(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(workout.exerciseIds());
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(workout.exerciseIds());
        long likeCount = feedReactionCountService.readAll(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeService.isLikedBy(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = commentService.getCommentLikeCounts(feed.getId());
        List<UUID> likedCommentIds = commentService.getLikedCommentIds(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(
                feed,
                workout,
                exerciseMuscles,
                muscles,
                comments,
                participants,
                likeCount,
                likedByMe,
                commentLikeCounts,
                likedCommentIds);
    }
}
