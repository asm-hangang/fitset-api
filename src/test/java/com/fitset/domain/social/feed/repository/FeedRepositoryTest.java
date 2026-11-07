package com.fitset.domain.social.feed.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.RepositoryTestSupport;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;

@DisplayName("피드 리포지토리")
class FeedRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID feedOf(UUID userId, FeedVisibility visibility) {
        return saveBenchFeed(userId, bench, visibility, false);
    }

    @Nested
    @DisplayName("좋아요·댓글 수 컬럼을 다룰 때")
    class ReactionCounts {

        @Test
        @DisplayName("증감은 컬럼에 더하고, 보정은 값으로 덮어쓰며, 피드별로 읽힌다")
        void addsUpdatesAndReads() {
            UUID feedId = feedOf(me, FeedVisibility.PUBLIC);
            UUID untouched = feedOf(me, FeedVisibility.PUBLIC);

            feedRepository.addReactionCounts(feedId, 3, 1);
            feedRepository.addReactionCounts(feedId, -1, 1);
            em.clear();
            List<FeedReactionCount> added = feedRepository.findReactionCountsByIdIn(List.of(feedId, untouched));
            feedRepository.updateReactionCounts(feedId, 10, 0);
            em.clear();

            assertThat(added).containsExactlyInAnyOrder(
                    new FeedReactionCount(feedId, 2, 2),
                    new FeedReactionCount(untouched, 0, 0));
            assertThat(feedRepository.findReactionCountsByIdIn(List.of(feedId)))
                    .containsExactly(new FeedReactionCount(feedId, 10, 0));
        }
    }

    @Nested
    @DisplayName("타임라인을 조회할 때")
    class FindTimelineIdPage {

        @Test
        @DisplayName("남의 비공개는 빼고 내 비공개는 넣는다")
        void excludesOthersPrivateIncludesMine() {
            UUID friendPublic = feedOf(friend, FeedVisibility.PUBLIC);
            feedOf(friend, FeedVisibility.PRIVATE);
            UUID myPrivate = feedOf(me, FeedVisibility.PRIVATE);
            feedOf(stranger, FeedVisibility.PUBLIC);

            Slice<UUID> page = feedRepository.findTimelineIdPage(
                    me, List.of(me, friend), FeedVisibility.visibleTo(false), PageRequest.of(0, 20));

            assertThat(page.getContent()).containsExactly(myPrivate, friendPublic);
        }

        @Test
        @DisplayName("페이지 크기보다 많으면 hasNext 가 참이다")
        void hasNextWhenMoreThanPageSize() {
            feedOf(friend, FeedVisibility.PUBLIC);
            UUID latest = feedOf(friend, FeedVisibility.PUBLIC);

            Slice<UUID> page = feedRepository.findTimelineIdPage(
                    me, List.of(friend), FeedVisibility.visibleTo(false), PageRequest.of(0, 1));

            assertThat(page.getContent()).containsExactly(latest);
            assertThat(page.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("사용자 피드를 조회할 때")
    class FindPageByUserId {

        @Test
        @DisplayName("다른 사람이 보면 비공개는 빠진다")
        void excludesPrivateWhenViewedByOthers() {
            UUID friendPublic = feedOf(friend, FeedVisibility.PUBLIC);
            feedOf(friend, FeedVisibility.PRIVATE);
            feedOf(stranger, FeedVisibility.PUBLIC);

            Slice<UUID> page = feedRepository.findIdPageByUserId(friend, FeedVisibility.visibleTo(false), PageRequest.of(0, 20));

            assertThat(page.getContent()).containsExactly(friendPublic);
        }

        @Test
        @DisplayName("본인이 보면 비공개도 최신순으로 온다")
        void includesPrivateLatestFirstWhenOwner() {
            UUID older = feedOf(me, FeedVisibility.PUBLIC);
            UUID newer = feedOf(me, FeedVisibility.PRIVATE);

            Slice<UUID> page = feedRepository.findIdPageByUserId(me, FeedVisibility.visibleTo(true), PageRequest.of(0, 20));

            assertThat(page.getContent()).containsExactly(newer, older);
        }
    }

    @Nested
    @DisplayName("최신 피드 페이지를 조회할 때")
    class FindLatestPage {

        @Test
        @DisplayName("비공개까지 최신순으로 준다")
        void returnsAllIncludingPrivateLatestFirst() {
            UUID older = feedOf(friend, FeedVisibility.PUBLIC);
            UUID newer = feedOf(stranger, FeedVisibility.PRIVATE);

            assertThat(feedRepository.findLatestPage(PageRequest.of(0, 20)).getContent())
                    .extracting(Feed::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    @DisplayName("고른 피드를 읽을 때")
    class FindAllByIdIn {

        @Test
        @DisplayName("고르지 않은 피드는 빠진다")
        void excludesUnselectedFeeds() {
            UUID older = feedOf(friend, FeedVisibility.PUBLIC);
            feedOf(friend, FeedVisibility.PUBLIC);
            UUID newer = feedOf(friend, FeedVisibility.PUBLIC);

            assertThat(feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(List.of(older, newer)))
                    .extracting(Feed::getId)
                    .containsExactly(newer, older);
        }
    }
}
