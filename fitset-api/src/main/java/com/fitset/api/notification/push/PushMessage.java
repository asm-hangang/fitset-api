package com.fitset.api.notification.push;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record PushMessage(
        String title,
        String body,
        Map<String, String> data
) {

    public static PushMessage of(Notification notification, UserProfile actor, UUID workoutId, String feedTitle, FeedComment comment) {
        String who = actor.getNickname() + "님이";
        Map<String, String> data = new HashMap<>();
        data.put("notificationId", notification.getId().toString());
        data.put("type", notification.getType().name());
        data.put("actorId", notification.getActorId().toString());
        if (notification.getFeedId() != null) {
            data.put("feedId", notification.getFeedId().toString());
        }
        if (workoutId != null) {
            data.put("workoutId", workoutId.toString());
        }
        if (notification.getCommentId() != null) {
            data.put("commentId", notification.getCommentId().toString());
        }

        return switch (notification.getType()) {
            case FEED_LIKE -> new PushMessage(who + " 응원했어요", feedTitle + " 기록에 응원을 보냈어요", data);
            case COMMENT -> new PushMessage(who + " 댓글을 남겼어요", comment.getContent(), data);
            case COMMENT_LIKE -> new PushMessage(who + " 내 댓글을 좋아해요", comment.getContent(), data);
            case FOLLOW -> new PushMessage(who + " 나를 팔로우했어요", "프로필을 둘러보세요", data);
        };
    }
}
