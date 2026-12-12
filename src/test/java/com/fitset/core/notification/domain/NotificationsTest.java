package com.fitset.core.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.Follow;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("알림 목록")
class NotificationsTest {

    private final UUID me = UUID.randomUUID();
    private final UUID liker = UUID.randomUUID();
    private final UUID follower = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(me));
    private final Notifications notifications = new Notifications(List.of(
            Notification.feedLike(feed, liker),
            Notification.feedLike(feed, follower),
            Notification.follow(new Follow(follower, me))));

    @Test
    @DisplayName("피드가 없는 알림은 빼고 피드를 겹치지 않게 돌려준다")
    void distinctFeedIdsWithoutNull() {
        assertThat(notifications.feedIds()).containsExactly(feed.getId());
    }

    @Test
    @DisplayName("알림을 일으킨 사람을 겹치지 않게 돌려준다")
    void distinctActorIds() {
        assertThat(notifications.actorIds()).containsExactly(liker, follower);
    }

    @Test
    @DisplayName("댓글이 없는 알림뿐이면 댓글은 비어 있다")
    void emptyCommentIdsWhenNoCommentNotification() {
        assertThat(notifications.commentIds()).isEmpty();
    }
}
