package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelinePage;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 서비스")
class FeedServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    FeedFanOutOutboxRepository feedFanOutOutboxRepository;

    @Mock
    HomeTimelineReader homeTimelineReader;

    @Mock
    FeedCardReader feedCardReader;

    @Mock
    FeedAuthorReader feedAuthorReader;

    @Mock
    FeedReactionCountReader feedReactionCountReader;

    @Mock
    FeedRemover feedRemover;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FeedService feedService;

    private final UUID viewer = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();
    private final Workout workout = FeedFixture.benchWorkout(UUID.randomUUID());

    private FeedCard cardOf(UUID authorId) {
        Workout workout = FeedFixture.benchWorkout(authorId);

        return FeedCard.of(FeedFixture.benchFeed(workout), workout, new ExerciseMuscles(List.of()), List.of());
    }

    private void reactionCounts(List<UUID> feedIds, FeedReactionCount... counts) {
        lenient()
                .when(feedReactionCountReader.readAll(feedIds))
                .thenReturn(FeedReactionCounts.of(List.of(counts), List.of()));
    }

    @Nested
    @DisplayName("타임라인 피드를 조회할 때")
    class GetFeeds {

        private final UUID followee = UUID.randomUUID();

        private void timelineOf(boolean hasNext, FeedCard... cards) {
            given(homeTimelineReader.read(viewer, PageQuery.of(0, 20)))
                    .willReturn(new HomeTimelinePage(List.of(cards), hasNext));
            reactionCounts(List.of(cards).stream().map(FeedCard::feedId).toList());
        }

        @Test
        @DisplayName("타임라인이 비어 있으면 빈 목록을 돌려준다")
        void returnsEmptyWhenTimelineIsEmpty() {
            timelineOf(false);

            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("타임라인 순서대로 작성자 프로필을 붙이고 다음 페이지 여부를 그대로 전한다")
        void attachesAuthorsInTimelineOrderAndPassesHasNext() {
            // given
            FeedCard followeeCard = cardOf(followee);
            FeedCard myCard = cardOf(viewer);
            timelineOf(true, followeeCard, myCard);
            given(feedAuthorReader.readAll(List.of(followee, viewer)))
                    .willReturn(List.of(
                            FeedAuthor.from(UserProfileFixture.profile(followee)),
                            FeedAuthor.from(UserProfileFixture.profile(viewer))));

            // when
            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(followeeCard.feedId(), myCard.feedId());
            assertThat(response.items().getFirst().author().userId()).isEqualTo(followee);
            assertThat(response.items().getFirst().author().nickname())
                    .isEqualTo(UserProfileFixture.nicknameOf(followee));
        }

        @Test
        @DisplayName("같은 작성자의 피드가 여럿이어도 작성자는 한 번만 읽는다")
        void readsEachAuthorOnce() {
            timelineOf(false, cardOf(followee), cardOf(followee));
            given(feedAuthorReader.readAll(List.of(followee)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));

            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items()).hasSize(2);
        }

        @Test
        @DisplayName("피드마다 좋아요·댓글 수와 내가 좋아요했는지를 붙인다")
        void attachesCountsAndLikedByMe() {
            // given
            FeedCard likedCard = cardOf(followee);
            FeedCard untouchedCard = cardOf(followee);
            List<UUID> feedIds = List.of(likedCard.feedId(), untouchedCard.feedId());
            timelineOf(false, likedCard, untouchedCard);
            given(feedAuthorReader.readAll(List.of(followee)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));
            reactionCounts(feedIds, new FeedReactionCount(likedCard.feedId(), 3, 2));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(List.of(likedCard.feedId()));

            // when
            List<FeedListResponse.FeedResponse> items =
                    feedService.getFeeds(viewer, PageQuery.of(0, 20)).items();

            // then
            assertThat(items.get(0).likeCount()).isEqualTo(3);
            assertThat(items.get(0).commentCount()).isEqualTo(2);
            assertThat(items.get(0).likedByMe()).isTrue();
            assertThat(items.get(1).likeCount()).isZero();
            assertThat(items.get(1).commentCount()).isZero();
            assertThat(items.get(1).likedByMe()).isFalse();
        }
    }

    @Nested
    @DisplayName("사용자 피드 목록을 조회할 때")
    class GetUserFeeds {

        private final UUID author = UUID.randomUUID();

        private void authorFeeds(List<FeedVisibility> visibilities, boolean hasNext, FeedCard... cards) {
            List<UUID> feedIds = List.of(cards).stream().map(FeedCard::feedId).toList();
            given(userProfileRepository.getByUserId(author)).willReturn(UserProfileFixture.profile(author));
            given(feedRepository.findIdPageByUserId(author, visibilities, pageable))
                    .willReturn(new SliceImpl<>(feedIds, pageable, hasNext));
            given(feedCardReader.readAll(feedIds)).willReturn(List.of(cards));
            reactionCounts(feedIds);
        }

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            authorFeeds(List.of(FeedVisibility.PUBLIC), false);

            FeedListResponse response = feedService.getUserFeeds(viewer, author, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("남의 피드는 공개 피드만 조회하고 작성자 프로필을 붙인다")
        void returnsPublicOnlyWithAuthorProfileForOthers() {
            // given
            FeedCard card = cardOf(author);
            authorFeeds(List.of(FeedVisibility.PUBLIC), true, card);

            // when
            FeedListResponse response = feedService.getUserFeeds(viewer, author, PageQuery.of(0, 20));

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(card.feedId());
                assertThat(item.author().userId()).isEqualTo(author);
                assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
            });
        }

        @Test
        @DisplayName("본인이면 비공개 피드까지 조회한다")
        void includesPrivateWhenOwner() {
            FeedCard card = cardOf(author);
            authorFeeds(List.of(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE), false, card);

            FeedListResponse response = feedService.getUserFeeds(author, author, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(card.feedId());
        }

        @Test
        @DisplayName("피드마다 좋아요·댓글 수와 내가 좋아요했는지를 붙인다")
        void attachesCountsAndLikedByMe() {
            // given
            FeedCard card = cardOf(author);
            List<UUID> feedIds = List.of(card.feedId());
            authorFeeds(List.of(FeedVisibility.PUBLIC), false, card);
            reactionCounts(feedIds, new FeedReactionCount(card.feedId(), 5, 1));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(feedIds);

            // when
            FeedListResponse.FeedResponse item = feedService
                    .getUserFeeds(viewer, author, PageQuery.of(0, 20))
                    .items()
                    .getFirst();

            // then
            assertThat(item.likeCount()).isEqualTo(5);
            assertThat(item.commentCount()).isEqualTo(1);
            assertThat(item.likedByMe()).isTrue();
        }
    }

    @Nested
    @DisplayName("피드 하나를 조회할 때")
    class GetFeed {

        private final UUID author = UUID.randomUUID();
        private final Workout authorWorkout = FeedFixture.benchWorkout(author);

        private Feed feedExists(FeedVisibility visibility, boolean hideWeight) {
            Feed feed = FeedFixture.feedOf(authorWorkout, visibility, hideWeight);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findById(feed.getId())).willReturn(Optional.of(feed));

            return feed;
        }

        private void cardAndAuthorOf(Feed feed) {
            given(feedCardReader.readAll(List.of(feed.getId())))
                    .willReturn(List.of(FeedCard.of(feed, authorWorkout, new ExerciseMuscles(List.of()), List.of())));
            given(feedAuthorReader.readAll(List.of(author)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(author))));
            reactionCounts(List.of(feed.getId()));
        }

        @Test
        @DisplayName("기록 요약과 작성자 프로필, 좋아요·댓글 수와 내가 좋아요했는지를 붙여 돌려준다")
        void returnsFeedWithAuthorAndCounts() {
            // given
            Feed feed = feedExists(FeedVisibility.PUBLIC, false);
            cardAndAuthorOf(feed);
            reactionCounts(List.of(feed.getId()), new FeedReactionCount(feed.getId(), 5, 1));
            given(feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), viewer))
                    .willReturn(true);

            // when
            FeedDetailResponse response = feedService.getFeed(viewer, feed.getId());

            // then
            assertThat(response.id()).isEqualTo(feed.getId());
            assertThat(response.workoutId()).isEqualTo(authorWorkout.getId());
            assertThat(response.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
            assertThat(response.totalVolume()).isEqualByComparingTo(authorWorkout.getTotalVolume());
            assertThat(response.likeCount()).isEqualTo(5);
            assertThat(response.commentCount()).isEqualTo(1);
            assertThat(response.likedByMe()).isTrue();
        }

        @Test
        @DisplayName("무게를 숨긴 피드는 남에게 총 볼륨과 최고 중량을 가린다")
        void hidesVolumeFromOthersWhenWeightHidden() {
            Feed feed = feedExists(FeedVisibility.PUBLIC, true);
            cardAndAuthorOf(feed);

            FeedDetailResponse response = feedService.getFeed(viewer, feed.getId());

            assertThat(response.hideWeight()).isTrue();
            assertThat(response.totalVolume()).isNull();
            assertThat(response.maxWeight()).isNull();
        }

        @Test
        @DisplayName("없는 피드면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenFeedMissing() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedService.getFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생하고 카드를 읽지 않는다")
        void notFoundWhenBlocked() {
            Feed feed = feedExists(FeedVisibility.PUBLIC, false);
            given(blockRepository.existsBetween(viewer, author)).willReturn(true);

            assertThatThrownBy(() -> feedService.getFeed(viewer, feed.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedCardReader, never()).readAll(any());
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생하고 카드를 읽지 않는다")
        void forbiddenWhenPrivate() {
            Feed feed = feedExists(FeedVisibility.PRIVATE, false);

            assertThatThrownBy(() -> feedService.getFeed(viewer, feed.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCardReader, never()).readAll(any());
        }
    }

    @Nested
    @DisplayName("기록이 저장됐을 때")
    class CreateFeed {

        private final UUID feedId = UUID.randomUUID();

        private void feedSaved() {
            given(feedRepository.save(any())).willAnswer(invocation -> {
                Feed feed = invocation.getArgument(0);
                ReflectionTestUtils.setField(feed, "id", feedId);
                return feed;
            });
        }

        @Test
        @DisplayName("공유 내용대로 피드를 만든다")
        void createsFeedFromShare() {
            feedSaved();

            feedService.createFeed(workout, new WorkoutShare("오운완", false, true, null));

            ArgumentCaptor<Feed> captor = ArgumentCaptor.forClass(Feed.class);
            verify(feedRepository).save(captor.capture());
            Feed feed = captor.getValue();
            assertThat(feed.getWorkoutId()).isEqualTo(workout.getId());
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
            assertThat(feed.getSharing().isHideHeartRate()).isTrue();
        }

        @Test
        @DisplayName("같은 트랜잭션에 fan-out 아웃박스를 남기고 피드 생성 이벤트를 발행한다")
        void savesOutboxAndPublishesFeedCreated() {
            feedSaved();

            feedService.createFeed(workout, new WorkoutShare(null, true, null, null));

            verify(feedFanOutOutboxRepository)
                    .save(argThat(outbox -> outbox.getFeedId().equals(feedId)));
            verify(eventPublisher).publishEvent(new FeedCreatedEvent(feedId));
        }
    }

    @Nested
    @DisplayName("기록이 수정됐을 때")
    class NotifyFeedChanged {

        @Test
        @DisplayName("피드가 있으면 그 피드 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChangedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.notifyFeedChanged(workout.getId());

            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 이벤트를 발행하지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedService.notifyFeedChanged(workout.getId());

            verify(eventPublisher, never()).publishEvent(any());
        }
    }

    @Nested
    @DisplayName("기록이 삭제됐을 때")
    class DeleteFeed {

        @Test
        @DisplayName("피드가 있으면 딸린 댓글·좋아요와 함께 지운다")
        void removesFeedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.deleteFeed(workout.getId());

            verify(feedRemover).remove(feed);
        }

        @Test
        @DisplayName("피드가 없으면 아무것도 지우지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedService.deleteFeed(workout.getId());

            verify(feedRemover, never()).remove(any());
        }
    }

    @Nested
    @DisplayName("피드 카드 캐시를 무효화할 때")
    class InvalidateCards {

        @Test
        @DisplayName("기록이 바뀌거나 피드가 지워지면 그 피드 카드를 무효화한다")
        void invalidatesChangedCards() {
            List<UUID> feedIds = List.of(UUID.randomUUID(), UUID.randomUUID());

            feedService.invalidateCards(feedIds);

            verify(feedCardReader).invalidateAll(feedIds);
        }
    }

    @Nested
    @DisplayName("작성자 캐시를 무효화할 때")
    class InvalidateAuthor {

        @Test
        @DisplayName("프로필이 바뀌면 그 작성자 캐시를 무효화한다")
        void invalidatesChangedAuthor() {
            UUID userId = UUID.randomUUID();

            feedService.invalidateAuthor(userId);

            verify(feedAuthorReader).invalidate(userId);
        }
    }
}
