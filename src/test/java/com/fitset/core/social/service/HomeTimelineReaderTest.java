package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelinePage;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FeedTimelineRedisRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("홈 타임라인 리더")
class HomeTimelineReaderTest {

    @Mock
    FeedTimelineRedisRepository feedTimelineRedisRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    FollowRepository followRepository;

    @Mock
    FeedCardReader feedCardReader;

    @InjectMocks
    HomeTimelineReader homeTimelineReader;

    private final UUID viewer = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();

    private FeedCard cardOf(UUID authorId, FeedVisibility visibility) {
        Workout workout = FeedFixture.benchWorkout(authorId);
        Feed feed = FeedFixture.feedOf(workout, visibility, false);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

        return FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
    }

    private void followingFollowee() {
        given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
    }

    private void readyTimelineOf(FeedCard... cards) {
        List<UUID> feedIds = Stream.of(cards).map(FeedCard::feedId).toList();
        given(feedTimelineRedisRepository.isReady(viewer)).willReturn(true);
        followingFollowee();
        given(feedTimelineRedisRepository.findFeedIds(eq(viewer), eq(0L), anyInt()))
                .willReturn(feedIds);
        given(feedRepository.findIdsByIdIn(feedIds)).willReturn(feedIds);
        given(feedCardReader.readAll(feedIds)).willReturn(List.of(cards));
    }

    @Nested
    @DisplayName("타임라인을 어디서 읽을지 고를 때")
    class ChooseSource {

        @Test
        @DisplayName("타임라인이 준비돼 있으면 Redis 의 순서대로 읽고 DB 타임라인 쿼리를 쓰지 않는다")
        void readsReadyTimelineFromRedis() {
            // given
            FeedCard newer = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard older = cardOf(viewer, FeedVisibility.PUBLIC);
            readyTimelineOf(newer, older);

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            assertThat(page.cards()).containsExactly(newer, older);
            assertThat(page.hasNext()).isFalse();
            verify(feedTimelineRedisRepository).findFeedIds(viewer, 0, 21);
            verify(feedTimelineRedisRepository, never()).rebuild(any(), any());
            verify(feedRepository, never()).findTimelineIdPage(any(), any(), any(), any());
        }

        @Test
        @DisplayName("타임라인이 없으면 DB 에서 읽은 최신 100개로 채운 뒤 Redis 에서 읽는다")
        void rebuildsMissingTimelineBeforeReading() {
            // given
            List<TimelineEntry> entries = List.of(new TimelineEntry(UUID.randomUUID(), Instant.now()));
            given(feedTimelineRedisRepository.isReady(viewer)).willReturn(false);
            followingFollowee();
            given(feedRepository.findTimelineEntries(
                            viewer,
                            List.of(viewer, followee),
                            List.of(FeedVisibility.PUBLIC),
                            PageRequest.of(0, FeedTimelineRedisRepository.CAPACITY)))
                    .willReturn(entries);

            // when
            homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            InOrder order = inOrder(feedRepository, feedTimelineRedisRepository);
            order.verify(feedRepository).findTimelineEntries(any(), any(), any(), any());
            order.verify(feedTimelineRedisRepository).rebuild(viewer, entries);
            order.verify(feedTimelineRedisRepository).findFeedIds(viewer, 0, 21);
            verify(feedRepository, never()).findTimelineIdPage(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Redis 에 닿지 않으면 DB 타임라인 쿼리로 읽는다")
        void readsDatabaseWhenRedisIsDown() {
            // given
            DataAccessException redisDown = new RedisConnectionFailureException("down");
            PageRequest firstPage = PageQuery.of(0, 20).toPageRequest();
            given(feedTimelineRedisRepository.isReady(viewer)).willThrow(redisDown);
            followingFollowee();
            given(feedRepository.findTimelineIdPage(
                            viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), firstPage))
                    .willReturn(new SliceImpl<>(List.of(), firstPage, false));

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            assertThat(page.cards()).isEmpty();
            verify(feedTimelineRedisRepository, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("타임라인 100개를 넘어서는 페이지는 Redis 를 보지 않고 DB 타임라인 쿼리로 읽는다")
        void readsPagesBeyondCapacityFromDatabase() {
            // given
            PageRequest fifthPage = PageQuery.of(4, 20).toPageRequest();
            followingFollowee();
            given(feedRepository.findTimelineIdPage(
                            viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), fifthPage))
                    .willReturn(new SliceImpl<>(List.of(), fifthPage, false));

            // when
            homeTimelineReader.read(viewer, PageQuery.of(4, 20));

            // then
            verify(feedTimelineRedisRepository, never()).isReady(any());
            verify(feedTimelineRedisRepository, never()).findFeedIds(any(), anyLong(), anyInt());
        }
    }

    @Nested
    @DisplayName("타임라인 한 페이지를 읽을 때")
    class ReadPage {

        @Test
        @DisplayName("타임라인에 한 개 더 있으면 다음 페이지가 있다고 알린다")
        void tellsHasNextWhenOneMoreExists() {
            // given
            FeedCard first = cardOf(followee, FeedVisibility.PUBLIC);
            given(feedTimelineRedisRepository.isReady(viewer)).willReturn(true);
            followingFollowee();
            given(feedTimelineRedisRepository.findFeedIds(viewer, 0, 2))
                    .willReturn(List.of(first.feedId(), UUID.randomUUID()));
            given(feedRepository.findIdsByIdIn(List.of(first.feedId()))).willReturn(List.of(first.feedId()));
            given(feedCardReader.readAll(List.of(first.feedId()))).willReturn(List.of(first));

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 1));

            // then
            assertThat(page.cards()).containsExactly(first);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("지워진 피드는 카드를 읽지 않고 뺀다")
        void excludesDeletedFeedBeforeReadingCards() {
            // given
            FeedCard kept = cardOf(followee, FeedVisibility.PUBLIC);
            UUID deletedFeedId = UUID.randomUUID();
            given(feedTimelineRedisRepository.isReady(viewer)).willReturn(true);
            followingFollowee();
            given(feedTimelineRedisRepository.findFeedIds(viewer, 0, 21))
                    .willReturn(List.of(kept.feedId(), deletedFeedId));
            given(feedRepository.findIdsByIdIn(List.of(kept.feedId(), deletedFeedId)))
                    .willReturn(List.of(kept.feedId()));
            given(feedCardReader.readAll(List.of(kept.feedId()))).willReturn(List.of(kept));

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            assertThat(page.cards()).containsExactly(kept);
            verify(feedTimelineRedisRepository, never()).deleteByUserId(any());
        }

        @Test
        @DisplayName("팔로우를 끊은 사용자의 피드가 남아 있으면 빼고, 다음 조회가 다시 채우도록 타임라인을 지운다")
        void excludesUnfollowedFeedAndResetsTimeline() {
            // given
            FeedCard kept = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard unfollowed = cardOf(UUID.randomUUID(), FeedVisibility.PUBLIC);
            readyTimelineOf(kept, unfollowed);

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            assertThat(page.cards()).containsExactly(kept);
            verify(feedTimelineRedisRepository).deleteByUserId(viewer);
        }

        @Test
        @DisplayName("팔로잉의 비공개 피드는 빼되 타임라인은 건드리지 않는다")
        void excludesPrivateFeedOfFolloweeWithoutTouchingTimeline() {
            // given
            FeedCard kept = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard hidden = cardOf(followee, FeedVisibility.PRIVATE);
            readyTimelineOf(kept, hidden);

            // when
            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            // then
            assertThat(page.cards()).containsExactly(kept);
            verify(feedTimelineRedisRepository, never()).deleteByUserId(any());
        }

        @Test
        @DisplayName("내 비공개 피드는 내 타임라인에 보여준다")
        void includesOwnPrivateFeed() {
            FeedCard mine = cardOf(viewer, FeedVisibility.PRIVATE);
            readyTimelineOf(mine);

            HomeTimelinePage page = homeTimelineReader.read(viewer, PageQuery.of(0, 20));

            assertThat(page.cards()).containsExactly(mine);
        }
    }
}
