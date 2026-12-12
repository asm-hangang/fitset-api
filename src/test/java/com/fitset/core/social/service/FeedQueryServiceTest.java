package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.repository.FeedAuthorRedisRepository;
import com.fitset.core.social.repository.FeedCardRedisRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 서비스")
class FeedQueryServiceTest {

    @Mock
    FeedService feedService;

    @Mock
    FeedTimelineService feedTimelineService;

    @Mock
    FeedCardRedisRepository feedCardRedisRepository;

    @Mock
    FeedAuthorRedisRepository feedAuthorRedisRepository;

    @Mock
    FeedReactionCountService feedReactionCountService;

    @Mock
    FeedLikeService feedLikeService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    FeedQueryService feedQueryService;

    @BeforeEach
    void setUp() {
        FeedCardQueryService cards = new FeedCardQueryService(feedService, workoutService, exerciseService);
        feedQueryService = new FeedQueryService(
                feedService,
                feedTimelineService,
                new FeedCardService(feedCardRedisRepository, cards),
                new FeedAuthorService(feedAuthorRedisRepository, profileService),
                feedReactionCountService,
                feedLikeService,
                profileService);
    }

    private final UUID viewer = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    private FeedCard cardOf(UUID authorId, FeedVisibility visibility) {
        Workout workout = FeedFixture.benchWorkout(authorId);
        Feed feed = FeedFixture.feedOf(workout, visibility, false);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

        return FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
    }

    private void reactionCounts(List<UUID> feedIds, FeedReactionCount... counts) {
        lenient()
                .when(feedReactionCountService.readAll(feedIds))
                .thenReturn(FeedReactionCounts.of(List.of(counts), List.of()));
    }

    @Nested
    @DisplayName("타임라인 피드를 조회할 때")
    class GetFeeds {

        private void timelineOf(boolean hasNext, FeedCard... cards) {
            List<UUID> feedIds = Stream.of(cards).map(FeedCard::feedId).toList();
            given(feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20)))
                    .willReturn(new HomeTimelineSlice(feedIds, Set.of(viewer, followee), hasNext));
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(cards));
            reactionCounts(feedIds);
        }

        @Test
        @DisplayName("타임라인이 비어 있으면 빈 목록을 돌려준다")
        void returnsEmptyWhenTimelineIsEmpty() {
            timelineOf(false);

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("타임라인 순서대로 작성자 프로필을 붙이고 다음 페이지 여부를 그대로 전한다")
        void attachesAuthorsInTimelineOrderAndPassesHasNext() {
            FeedCard followeeCard = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard myCard = cardOf(viewer, FeedVisibility.PUBLIC);
            timelineOf(true, followeeCard, myCard);
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(followee, viewer)))
                    .willReturn(List.of(
                            FeedAuthor.from(UserProfileFixture.profile(followee)),
                            FeedAuthor.from(UserProfileFixture.profile(viewer))));

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.hasNext()).isTrue();
            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(followeeCard.feedId(), myCard.feedId());
            assertThat(response.items().getFirst().author().userId()).isEqualTo(followee);
            verify(profileService, never()).getProfilesByUserIds(any());
        }

        @Test
        @DisplayName("팔로우를 끊은 사용자의 피드가 남아 있으면 빼고 타임라인을 초기화한다")
        void excludesUnfollowedFeedAndResetsTimeline() {
            FeedCard kept = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard unfollowed = cardOf(UUID.randomUUID(), FeedVisibility.PUBLIC);
            List<UUID> feedIds = List.of(kept.feedId(), unfollowed.feedId());
            given(feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20)))
                    .willReturn(new HomeTimelineSlice(feedIds, Set.of(viewer, followee), false));
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(kept, unfollowed));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));
            reactionCounts(List.of(kept.feedId()));

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(kept.feedId());
            verify(feedTimelineService).resetFollowerTimeline(viewer);
        }

        @Test
        @DisplayName("팔로잉의 비공개 피드는 빼되 타임라인은 건드리지 않는다")
        void excludesPrivateFeedOfFolloweeWithoutResettingTimeline() {
            FeedCard kept = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard hidden = cardOf(followee, FeedVisibility.PRIVATE);
            List<UUID> feedIds = List.of(kept.feedId(), hidden.feedId());
            given(feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20)))
                    .willReturn(new HomeTimelineSlice(feedIds, Set.of(viewer, followee), false));
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(kept, hidden));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));
            reactionCounts(List.of(kept.feedId()));

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(kept.feedId());
            verify(feedTimelineService, never()).resetFollowerTimeline(any());
        }

        @Test
        @DisplayName("내 비공개 피드는 내 타임라인에 보여준다")
        void includesOwnPrivateFeed() {
            FeedCard mine = cardOf(viewer, FeedVisibility.PRIVATE);
            timelineOf(false, mine);
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(viewer)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(viewer))));

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(mine.feedId());
        }

        @Test
        @DisplayName("캐시에 없는 카드·작성자만 DB 로 만들어 캐시에 채우고 요청한 순서를 지킨다")
        void buildsOnlyMissingCardsAndAuthorsAndKeepsOrder() {
            Workout cachedWorkout = FeedFixture.benchWorkout(followee);
            Feed cachedFeed = FeedFixture.benchFeed(cachedWorkout);
            FeedCard cachedCard = FeedCard.of(cachedFeed, cachedWorkout, new ExerciseMuscles(List.of()), List.of());

            Workout missingWorkout = FeedFixture.benchWorkout(viewer);
            Feed missingFeed = FeedFixture.benchFeed(missingWorkout);
            UUID exerciseId = missingWorkout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            List<UUID> feedIds = List.of(missingFeed.getId(), cachedFeed.getId());

            given(feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20)))
                    .willReturn(new HomeTimelineSlice(feedIds, Set.of(viewer, followee), false));
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(cachedCard));
            given(feedService.getFeedsByIds(List.of(missingFeed.getId()))).willReturn(List.of(missingFeed));
            given(workoutService.getWorkoutsByIds(List.of(missingWorkout.getId())))
                    .willReturn(List.of(missingWorkout));
            given(exerciseService.getExerciseMusclesByExerciseIds(Set.of(exerciseId)))
                    .willReturn(ExerciseMuscles.from(
                            List.of(ExerciseFixture.withMuscles(exerciseId, List.of(chestId), List.of()))));
            given(exerciseService.getMusclesByExerciseIds(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));

            FeedAuthor cachedAuthor = FeedAuthor.from(UserProfileFixture.profile(followee));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(viewer, followee)))
                    .willReturn(List.of(cachedAuthor));
            given(profileService.getProfilesByUserIds(List.of(viewer)))
                    .willReturn(List.of(UserProfileFixture.profile(viewer)));
            reactionCounts(feedIds, new FeedReactionCount(missingFeed.getId(), 3, 2));
            given(feedLikeService.findFeedIdsLikedBy(viewer, feedIds)).willReturn(List.of(missingFeed.getId()));

            FeedListResponse response = feedQueryService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(missingFeed.getId(), cachedFeed.getId());
            assertThat(response.items().getFirst().title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(response.items().getFirst().likeCount()).isEqualTo(3);
            assertThat(response.items().getFirst().likedByMe()).isTrue();
            verify(feedCardRedisRepository).saveAllIfAbsent(any());
            verify(feedAuthorRedisRepository)
                    .saveAllIfAbsent(List.of(FeedAuthor.from(UserProfileFixture.profile(viewer))));
        }
    }

    @Nested
    @DisplayName("사용자 피드 목록을 조회할 때")
    class GetUserFeeds {

        private final UUID author = UUID.randomUUID();

        @Test
        @DisplayName("작성자 프로필과 좋아요·댓글 수와 내가 좋아요했는지를 붙여 돌려준다")
        void returnsUserFeedsWithAuthorAndCounts() {
            FeedCard card = cardOf(author, FeedVisibility.PUBLIC);
            List<UUID> feedIds = List.of(card.feedId());
            given(profileService.getByUserId(author)).willReturn(UserProfileFixture.profile(author));
            given(feedService.getUserFeedIdPage(viewer, author, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(feedIds, pageable, true));
            given(feedCardRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(card));
            reactionCounts(feedIds, new FeedReactionCount(card.feedId(), 5, 1));
            given(feedLikeService.findFeedIdsLikedBy(viewer, feedIds)).willReturn(feedIds);

            FeedListResponse response = feedQueryService.getUserFeeds(viewer, author, PageQuery.of(0, 20));

            assertThat(response.hasNext()).isTrue();
            assertThat(response.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(card.feedId());
                assertThat(item.author().userId()).isEqualTo(author);
                assertThat(item.likeCount()).isEqualTo(5);
                assertThat(item.commentCount()).isEqualTo(1);
                assertThat(item.likedByMe()).isTrue();
            });
        }
    }

    @Nested
    @DisplayName("피드 하나를 조회할 때")
    class GetFeed {

        private final UUID author = UUID.randomUUID();
        private final Workout authorWorkout = FeedFixture.benchWorkout(author);

        @Test
        @DisplayName("기록 요약과 작성자 프로필, 반응 수와 좋아요 여부를 돌려준다")
        void returnsFeedWithAuthorAndCounts() {
            Feed feed = FeedFixture.feedOf(authorWorkout, FeedVisibility.PUBLIC, false);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedCard card = FeedCard.of(feed, authorWorkout, new ExerciseMuscles(List.of()), List.of());
            given(feedService.getVisibleFeed(viewer, feed.getId())).willReturn(feed);
            given(feedCardRedisRepository.findAllByFeedIdIn(List.of(feed.getId())))
                    .willReturn(List.of(card));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(author)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(author))));
            reactionCounts(List.of(feed.getId()), new FeedReactionCount(feed.getId(), 5, 1));
            given(feedLikeService.isLikedBy(feed.getId(), viewer)).willReturn(true);

            FeedDetailResponse response = feedQueryService.getFeed(viewer, feed.getId());

            assertThat(response.id()).isEqualTo(feed.getId());
            assertThat(response.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
            assertThat(response.likeCount()).isEqualTo(5);
            assertThat(response.commentCount()).isEqualTo(1);
            assertThat(response.likedByMe()).isTrue();
        }

        @Test
        @DisplayName("무게를 숨긴 피드는 남에게 총 볼륨과 최고 중량을 가린다")
        void hidesVolumeFromOthersWhenWeightHidden() {
            Feed feed = FeedFixture.feedOf(authorWorkout, FeedVisibility.PUBLIC, true);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedCard card = FeedCard.of(feed, authorWorkout, new ExerciseMuscles(List.of()), List.of());
            given(feedService.getVisibleFeed(viewer, feed.getId())).willReturn(feed);
            given(feedCardRedisRepository.findAllByFeedIdIn(List.of(feed.getId())))
                    .willReturn(List.of(card));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(author)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(author))));
            reactionCounts(List.of(feed.getId()));

            FeedDetailResponse response = feedQueryService.getFeed(viewer, feed.getId());

            assertThat(response.hideWeight()).isTrue();
            assertThat(response.totalVolume()).isNull();
            assertThat(response.maxWeight()).isNull();
        }

        @Test
        @DisplayName("볼 수 없는 피드면 카드를 읽지 않는다")
        void doesNotReadCardWhenFeedNotVisible() {
            UUID feedId = UUID.randomUUID();
            given(feedService.getVisibleFeed(viewer, feedId))
                    .willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_FORBIDDEN));

            assertThatThrownBy(() -> feedQueryService.getFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedCardRedisRepository, never()).findAllByFeedIdIn(any());
        }
    }
}
