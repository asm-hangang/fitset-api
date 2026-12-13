package com.fitset.core.notification.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.user.domain.UserProfile;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record PushMessage(String title, String body, Map<String, String> data) {

    public static @Nullable PushMessage createIfPresent(
            Notification notification, UserProfile actor, @Nullable Feed feed, @Nullable FeedComment comment) {
        if (notification.getType() != NotificationType.FOLLOW && feed == null) {
            return null;
        }

        String who = actor.getNickname().getValue() + "님이";
        Map<String, String> data = dataOf(notification, feed);

        return switch (notification.getType()) {
            case FEED_LIKE ->
                new PushMessage(who + " 응원했어요", requireNonNull(feed).getTitle() + " 기록에 응원을 보냈어요", data);
            case COMMENT -> comment == null ? null : new PushMessage(who + " 댓글을 남겼어요", comment.getContent(), data);
            case COMMENT_LIKE ->
                comment == null ? null : new PushMessage(who + " 내 댓글을 좋아해요", comment.getContent(), data);
            case FOLLOW -> new PushMessage(who + " 나를 팔로우했어요", "프로필을 둘러보세요", data);
        };
    }

    private static Map<String, String> dataOf(Notification notification, @Nullable Feed feed) {
        Map<String, String> data = new HashMap<>();
        data.put("notificationId", notification.getId().toString());
        data.put("type", notification.getType().name());
        data.put("actorId", notification.getActorId().toString());
        if (notification.getFeedId() != null) {
            data.put("feedId", notification.getFeedId().toString());
        }
        if (feed != null) {
            data.put("workoutId", feed.getWorkoutId().toString());
        }
        if (notification.getCommentId() != null) {
            data.put("commentId", notification.getCommentId().toString());
        }

        return data;
    }
}
