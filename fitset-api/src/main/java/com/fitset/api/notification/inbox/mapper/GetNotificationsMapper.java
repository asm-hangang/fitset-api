package com.fitset.api.notification.inbox.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.notification.inbox.GetNotificationsUseCase.Output;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class GetNotificationsMapper {

    private GetNotificationsMapper() {
    }

    public static Output toOutput(
            Slice<Notification> notifications,
            List<UserProfile> actors,
            List<Feed> feeds,
            List<Workout> workouts,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            List<FeedComment> comments
    ) {
        Map<UUID, UserProfile> actorByUserId = actors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Feed> feedById = feeds.stream().collect(toMap(Feed::getId, identity()));
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, FeedComment> commentById = comments.stream().collect(toMap(FeedComment::getId, identity()));

        return new Output(
                notifications.getContent().stream()
                        .map(notification -> {
                            UserProfile actor = requireNonNull(actorByUserId.get(notification.getActorId()));
                            Feed feed = feedById.get(notification.getFeedId());
                            return new Output.Notification(
                                    notification.getId(),
                                    notification.getType(),
                                    new Output.Notification.Actor(
                                            actor.getUserId(), actor.getNickname(), actor.getProfileImageUrl()),
                                    notification.getFeedId(),
                                    feed == null ? null : feed.getWorkoutId(),
                                    feed == null ? null
                                            : requireNonNull(workoutById.get(feed.getWorkoutId()))
                                                    .title(exerciseMuscles, muscles),
                                    notification.getCommentId(),
                                    Optional.ofNullable(commentById.get(notification.getCommentId()))
                                            .map(FeedComment::getContent)
                                            .orElse(null),
                                    notification.isRead(),
                                    notification.getCreatedAt());
                        })
                        .toList(),
                notifications.hasNext());
    }
}
