package com.fitset.core.social.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.FeedReaction;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("피드 반응 수 변경 이벤트")
class FeedReactionChangedEventTest {

    private final UUID feedId = UUID.randomUUID();

    @Test
    @DisplayName("좋아요를 누르면 좋아요 수가 1 늘고 취소하면 1 준다")
    void likeDelta() {
        assertThat(FeedReactionChangedEvent.liked(feedId))
                .isEqualTo(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1));
        assertThat(FeedReactionChangedEvent.unliked(feedId))
                .isEqualTo(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1));
    }

    @Test
    @DisplayName("댓글을 달면 댓글 수가 1 늘고 지우면 지운 만큼 준다")
    void commentDelta() {
        assertThat(FeedReactionChangedEvent.commented(feedId))
                .isEqualTo(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, 1));
        assertThat(FeedReactionChangedEvent.commentsRemoved(feedId, 3))
                .isEqualTo(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -3));
    }
}
