package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("피드 댓글 목록")
class FeedCommentsTest {

    private final UUID feedAuthor = UUID.randomUUID();
    private final UUID commenter = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UUID otherFeedId = UUID.randomUUID();
    private final FeedComments comments = new FeedComments(List.of(
            new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT),
            new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT),
            new FeedComment(otherFeedId, feedAuthor, FeedFixture.COMMENT_CONTENT)));

    @Test
    @DisplayName("댓글 단 사람을 겹치지 않게 돌려준다")
    void distinctAuthors() {
        assertThat(comments.authorIds()).containsExactlyInAnyOrder(commenter, feedAuthor);
    }

    @Test
    @DisplayName("피드 참여자는 피드 작성자와 댓글 단 사람이다")
    void participantsAreFeedAuthorAndCommenters() {
        Feed feed = FeedFixture.benchFeed(feedAuthor);
        FeedComments onlyCommenter =
                new FeedComments(List.of(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT)));

        assertThat(onlyCommenter.participantIdsOf(feed)).containsExactlyInAnyOrder(feedAuthor, commenter);
        assertThat(new FeedComments(List.of()).participantIdsOf(feed)).containsExactly(feedAuthor);
    }

    @Test
    @DisplayName("댓글이 달린 피드를 겹치지 않게 처음 나온 순서대로 돌려준다")
    void distinctFeedIdsInOrder() {
        assertThat(comments.feedIds()).containsExactly(feedId, otherFeedId);
    }
}
