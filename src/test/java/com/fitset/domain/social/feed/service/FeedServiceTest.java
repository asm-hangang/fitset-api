package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.FeedListResponse;
import com.fitset.domain.exercise.ExerciseMuscle;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.MuscleRole;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedAuthor;
import com.fitset.domain.social.feed.domain.FeedCard;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedLike;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.domain.social.feed.repository.FeedAuthorRedisRepository;
import com.fitset.domain.social.feed.repository.FeedCardRedisRepository;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.repository.FeedTimelineRedisRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutShare;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 서비스")
class FeedServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock FeedTimelineRedisRepository feedTimelineRedisRepository;
    @Mock FeedCardRedisRepository feedCardRedisRepository;
    @Mock FeedAuthorRedisRepository feedAuthorRedisRepository;
    @Mock FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) BlockRepository blockRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @InjectMocks FeedService feedService;

    private final UUID viewer = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    private void exerciseMusclesEmptyByDefault() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void reactionCounts(UUID feedId, long likeCount, long commentCount) {
        given(feedRepository.findReactionCountsByIdIn(List.of(feedId)))
                .willReturn(List.of(new FeedReactionCount(feedId, likeCount, commentCount)));
    }

    private final Workout workout = FeedFixture.benchWorkout(UUID.randomUUID());

    @Nested
    @DisplayName("타임라인 피드를 조회할 때")
    class GetFeeds {

        private static final String REBUILD_TOKEN = "rebuild-token";

        private final UUID followee = UUID.randomUUID();

        @BeforeEach
        void setUp() {
            exerciseMusclesEmptyByDefault();
        }

        private void timelineFeeds(List<UUID> timelineFeedIds, Feed... feeds) {
            given(feedTimelineRedisRepository.isReady(viewer)).willReturn(true);
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
            given(feedTimelineRedisRepository.findFeedIds(eq(viewer), eq(0L), anyInt())).willReturn(timelineFeedIds);
            lenient().when(feedRepository.findAllByIdIn(any())).thenReturn(List.of(feeds));
            lenient().when(feedRepository.findIdsByIdIn(any())).thenAnswer(invocation -> List.copyOf(invocation.<Collection<UUID>>getArgument(0)));
        }

        private void missingTimelineRebuiltWith(List<TimelineEntry> entries, boolean finished) {
            given(feedTimelineRedisRepository.isReady(viewer)).willReturn(false);
            given(feedTimelineRedisRepository.startRebuild(viewer)).willReturn(REBUILD_TOKEN);
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
            given(feedRepository.findTimelineEntries(viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC),
                    PageRequest.of(0, FeedTimelineRedisRepository.CAPACITY))).willReturn(entries);
            given(feedTimelineRedisRepository.finishRebuild(viewer, REBUILD_TOKEN, entries)).willReturn(finished);
        }

        private void timelineFeeds(Feed... feeds) {
            timelineFeeds(List.of(feeds).stream().map(Feed::getId).toList(), feeds);
        }

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            timelineFeeds();

            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("타임라인에 한 개 더 있으면 다음 페이지가 있다고 알린다")
        void passesHasNext() {
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            timelineFeeds(List.of(feed.getId(), UUID.randomUUID()), feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(userProfileRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 1));

            assertThat(response.items()).singleElement().extracting(FeedListResponse.FeedResponse::id).isEqualTo(feed.getId());
            assertThat(response.hasNext()).isTrue();
            verify(feedTimelineRedisRepository).findFeedIds(viewer, 0, 2);
            verify(feedRepository).findAllByIdIn(List.of(feed.getId()));
        }

        @Test
        @DisplayName("피드마다 좋아요·댓글 수와 내가 좋아요했는지를 붙인다")
        void attachesCountsAndLikedByMe() {
            // given
            Workout likedWorkout = FeedFixture.benchWorkout(followee);
            Workout untouchedWorkout = FeedFixture.benchWorkout(viewer);
            Feed likedFeed = FeedFixture.benchFeed(likedWorkout);
            Feed untouchedFeed = FeedFixture.benchFeed(untouchedWorkout);
            List<UUID> feedIds = List.of(likedFeed.getId(), untouchedFeed.getId());
            timelineFeeds(likedFeed, untouchedFeed);
            given(workoutRepository.findAllByIdIn(List.of(likedWorkout.getId(), untouchedWorkout.getId())))
                    .willReturn(List.of(likedWorkout, untouchedWorkout));
            given(userProfileRepository.findAllByUserIdIn(List.of(followee, viewer)))
                    .willReturn(List.of(UserProfileFixture.profile(followee), UserProfileFixture.profile(viewer)));
            given(feedRepository.findReactionCountsByIdIn(feedIds))
                    .willReturn(List.of(new FeedReactionCount(likedFeed.getId(), 3, 2)));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(List.of(likedFeed.getId()));

            // when
            List<FeedListResponse.FeedResponse> items = feedService.getFeeds(viewer, PageQuery.of(0, 20)).items();

            // then
            assertThat(items).extracting(FeedListResponse.FeedResponse::id).containsExactly(likedFeed.getId(), untouchedFeed.getId());
            assertThat(items.get(0).likeCount()).isEqualTo(3);
            assertThat(items.get(0).commentCount()).isEqualTo(2);
            assertThat(items.get(0).likedByMe()).isTrue();
            assertThat(items.get(1).likeCount()).isZero();
            assertThat(items.get(1).commentCount()).isZero();
            assertThat(items.get(1).likedByMe()).isFalse();
        }

        @Test
        @DisplayName("작성자 프로필과 기록 요약을 붙인다")
        void attachesAuthorProfileAndWorkoutSummary() {
            // given
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            timelineFeeds(feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(new ExerciseMuscles(List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));
            given(userProfileRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            // when
            FeedListResponse.FeedResponse item = feedService.getFeeds(viewer, PageQuery.of(0, 20)).items().getFirst();

            // then
            assertThat(item.author().userId()).isEqualTo(followee);
            assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(followee));
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(item.exerciseCount()).isEqualTo(1);
            assertThat(item.setCount()).isEqualTo(2);
            assertThat(item.primaryMuscles()).singleElement().satisfies(muscle -> {
                assertThat(muscle.muscleId()).isEqualTo(chestId);
                assertThat(muscle.activation()).isEqualTo(100);
            });
        }

        @Test
        @DisplayName("캐시에 카드와 작성자가 있으면 피드·기록·근육·프로필을 DB 에서 읽지 않는다")
        void readsCachedCardsAndAuthorsWithoutDatabase() {
            // given
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            FeedCard card = FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
            timelineFeeds(List.of(feed.getId()));
            given(feedCardRedisRepository.findAllByFeedIdIn(List.of(feed.getId()))).willReturn(List.of(card));
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));

            // when
            FeedListResponse.FeedResponse item = feedService.getFeeds(viewer, PageQuery.of(0, 20)).items().getFirst();

            // then
            assertThat(item.id()).isEqualTo(feed.getId());
            assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(followee));
            verify(feedRepository, never()).findAllByIdIn(any());
            verify(workoutRepository, never()).findAllByIdIn(any());
            verify(userProfileRepository, never()).findAllByUserIdIn(any());
        }

        @Test
        @DisplayName("지워진 피드는 캐시에 카드가 남아 있어도 보여주지 않는다")
        void hidesDeletedFeedEvenIfCardIsCached() {
            // given
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed deleted = FeedFixture.benchFeed(workout);
            timelineFeeds(List.of(deleted.getId()));
            given(feedRepository.findIdsByIdIn(List.of(deleted.getId()))).willReturn(List.of());

            // when
            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            verify(feedCardRedisRepository, never()).findAllByFeedIdIn(List.of(deleted.getId()));
        }

        @Test
        @DisplayName("캐시에 없는 카드·작성자만 DB 로 만들어 캐시에 채우고 타임라인 순서를 지킨다")
        void buildsOnlyMissingCardsAndKeepsTimelineOrder() {
            // given
            Workout cachedWorkout = FeedFixture.benchWorkout(followee);
            Feed cachedFeed = FeedFixture.benchFeed(cachedWorkout);
            Workout missingWorkout = FeedFixture.benchWorkout(followee);
            Feed missingFeed = FeedFixture.benchFeed(missingWorkout);
            FeedCard cachedCard = FeedCard.of(cachedFeed, cachedWorkout, new ExerciseMuscles(List.of()), List.of());
            timelineFeeds(List.of(missingFeed.getId(), cachedFeed.getId()), missingFeed);
            given(feedCardRedisRepository.findAllByFeedIdIn(List.of(missingFeed.getId(), cachedFeed.getId()))).willReturn(List.of(cachedCard));
            given(workoutRepository.findAllByIdIn(List.of(missingWorkout.getId()))).willReturn(List.of(missingWorkout));
            given(userProfileRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            // when
            List<FeedListResponse.FeedResponse> items = feedService.getFeeds(viewer, PageQuery.of(0, 20)).items();

            // then
            assertThat(items).extracting(FeedListResponse.FeedResponse::id).containsExactly(missingFeed.getId(), cachedFeed.getId());
            verify(feedRepository).findAllByIdIn(List.of(missingFeed.getId()));
            ArgumentCaptor<List<FeedCard>> savedCards = ArgumentCaptor.captor();
            verify(feedCardRedisRepository).saveAllIfAbsent(savedCards.capture());
            assertThat(savedCards.getValue()).extracting(FeedCard::feedId).containsExactly(missingFeed.getId());
            verify(feedAuthorRedisRepository).saveAllIfAbsent(List.of(FeedAuthor.from(UserProfileFixture.profile(followee))));
        }

        @Test
        @DisplayName("타임라인이 준비돼 있으면 Redis 의 순서대로 조회하고 DB 타임라인 쿼리를 쓰지 않는다")
        void readsReadyTimelineFromRedis() {
            timelineFeeds();

            feedService.getFeeds(viewer, PageQuery.of(0, 20));

            verify(feedTimelineRedisRepository).findFeedIds(viewer, 0, 21);
            verify(feedRepository, never()).findTimelineIdPage(any(), any(), any(), any());
            verify(feedTimelineRedisRepository, never()).startRebuild(any());
        }

        @Test
        @DisplayName("타임라인이 없으면 DB 를 읽기 전에 재구축 표시를 남기고 최신 100개로 채운 뒤 조회한다")
        void rebuildsMissingTimelineBeforeReadingDatabase() {
            // given
            List<TimelineEntry> entries = List.of(new TimelineEntry(UUID.randomUUID(), Instant.now()));
            missingTimelineRebuiltWith(entries, true);
            given(feedTimelineRedisRepository.findFeedIds(viewer, 0, 21)).willReturn(List.of());

            // when
            feedService.getFeeds(viewer, PageQuery.of(0, 20));

            // then
            InOrder inOrder = inOrder(feedTimelineRedisRepository, followRepository, feedRepository);
            inOrder.verify(feedTimelineRedisRepository).startRebuild(viewer);
            inOrder.verify(followRepository).findFolloweeIdsByFollowerId(viewer);
            inOrder.verify(feedRepository).findTimelineEntries(any(), any(), any(), any());
            inOrder.verify(feedTimelineRedisRepository).finishRebuild(viewer, REBUILD_TOKEN, entries);
            inOrder.verify(feedTimelineRedisRepository).findFeedIds(viewer, 0, 21);
        }

        @Test
        @DisplayName("더 늦게 시작한 재구축이나 팔로우 변경에 밀려 다시 채우지 못하면 이번 요청은 DB 타임라인 쿼리로 조회한다")
        void readsDatabaseWhenRebuildIsSuperseded() {
            missingTimelineRebuiltWith(List.of(), false);
            given(feedRepository.findTimelineIdPage(viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), pageable))
                    .willReturn(new SliceImpl<>(List.of(), pageable, false));

            feedService.getFeeds(viewer, PageQuery.of(0, 20));

            verify(feedTimelineRedisRepository, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("Redis 에 닿지 않으면 DB 타임라인 쿼리로 조회한다")
        void readsDatabaseWhenRedisIsDown() {
            given(feedTimelineRedisRepository.isReady(viewer)).willThrow(new RedisConnectionFailureException("down"));
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
            given(feedRepository.findTimelineIdPage(viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), pageable))
                    .willReturn(new SliceImpl<>(List.of(), pageable, false));

            FeedListResponse response = feedService.getFeeds(viewer, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            verify(feedTimelineRedisRepository, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("타임라인 100개를 넘어서는 페이지는 Redis 를 보지 않고 DB 타임라인 쿼리로 조회한다")
        void readsPagesBeyondCapacityFromDatabase() {
            PageRequest fifthPage = PageQuery.of(4, 20).toPageRequest();
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
            given(feedRepository.findTimelineIdPage(viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), fifthPage))
                    .willReturn(new SliceImpl<>(List.of(), fifthPage, false));

            feedService.getFeeds(viewer, PageQuery.of(4, 20));

            verify(feedTimelineRedisRepository, never()).isReady(any());
            verify(feedTimelineRedisRepository, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("팔로우를 끊은 사용자의 피드·남의 비공개 피드·지워진 피드는 보여주지 않되 타임라인은 건드리지 않는다")
        void hidesStaleFeedsWithoutTouchingTimeline() {
            // given
            Workout keptWorkout = FeedFixture.benchWorkout(followee);
            Workout unfollowedWorkout = FeedFixture.benchWorkout(UUID.randomUUID());
            Workout hiddenWorkout = FeedFixture.benchWorkout(followee);
            Feed kept = FeedFixture.benchFeed(keptWorkout);
            Feed unfollowed = FeedFixture.benchFeed(unfollowedWorkout);
            Feed hidden = FeedFixture.feedOf(hiddenWorkout, FeedVisibility.PRIVATE, false);
            ReflectionTestUtils.setField(hidden, "id", UUID.randomUUID());
            UUID deletedFeedId = UUID.randomUUID();
            timelineFeeds(List.of(kept.getId(), unfollowed.getId(), hidden.getId(), deletedFeedId), kept, unfollowed, hidden);
            given(workoutRepository.findAllByIdIn(List.of(keptWorkout.getId(), unfollowedWorkout.getId(), hiddenWorkout.getId())))
                    .willReturn(List.of(keptWorkout, unfollowedWorkout, hiddenWorkout));
            given(userProfileRepository.findAllByUserIdIn(List.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            // when
            List<FeedListResponse.FeedResponse> items = feedService.getFeeds(viewer, PageQuery.of(0, 20)).items();

            // then
            assertThat(items).extracting(FeedListResponse.FeedResponse::id).containsExactly(kept.getId());
            verify(feedTimelineRedisRepository, never()).deleteByUserId(any());
        }
    }

    @Nested
    @DisplayName("사용자 피드 목록을 조회할 때")
    class GetUserFeeds {

        private final UUID author = UUID.randomUUID();

        @BeforeEach
        void setUp() {
            exerciseMusclesEmptyByDefault();
        }

        private void authorFeeds(UUID loginUserId, List<FeedVisibility> visibilities, boolean hasNext, Feed... feeds) {
            given(userProfileRepository.getByUserId(author)).willReturn(UserProfileFixture.profile(author));
            List<UUID> feedIds = List.of(feeds).stream().map(Feed::getId).toList();
            given(feedRepository.findIdPageByUserId(author, visibilities, pageable))
                    .willReturn(new SliceImpl<>(feedIds, pageable, hasNext));
            lenient().when(feedRepository.findAllByIdIn(feedIds)).thenReturn(List.of(feeds));
        }

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            authorFeeds(viewer, List.of(FeedVisibility.PUBLIC), false);

            FeedListResponse response = feedService.getUserFeeds(viewer, author, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("남의 피드는 공개 피드만 조회하고 작성자 프로필을 붙인다")
        void returnsPublicOnlyWithAuthorProfileForOthers() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            authorFeeds(viewer, List.of(FeedVisibility.PUBLIC), true, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            FeedListResponse response = feedService.getUserFeeds(viewer, author, PageQuery.of(0, 20));

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(feed.getId());
                assertThat(item.author().userId()).isEqualTo(author);
                assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
            });
        }

        @Test
        @DisplayName("본인이면 비공개 피드까지 조회한다")
        void includesPrivateWhenOwner() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            authorFeeds(author, List.of(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            FeedListResponse response = feedService.getUserFeeds(author, author, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).extracting(FeedListResponse.FeedResponse::id).containsExactly(feed.getId());
        }

        @Test
        @DisplayName("피드마다 좋아요·댓글 수와 내가 좋아요했는지를 붙인다")
        void attachesCountsAndLikedByMe() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            List<UUID> feedIds = List.of(feed.getId());
            authorFeeds(viewer, List.of(FeedVisibility.PUBLIC), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            reactionCounts(feed.getId(), 5, 1);
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(feedIds);

            // when
            FeedListResponse.FeedResponse item = feedService.getUserFeeds(viewer, author, PageQuery.of(0, 20)).items().getFirst();

            // then
            assertThat(item.likeCount()).isEqualTo(5);
            assertThat(item.commentCount()).isEqualTo(1);
            assertThat(item.likedByMe()).isTrue();
        }
    }

    @Nested
    @DisplayName("피드에 좋아요를 누를 때")
    class LikeFeed {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();
        private final UUID author = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(author);

        private void feedVisible() {
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
        }

        @Test
        @DisplayName("처음 누르면 좋아요를 저장하고 이벤트를 발행한다")
        void savesLikeAndPublishesEventOnFirstLike() {
            // given
            feedVisible();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(false);

            // when
            feedService.likeFeed(liker, feedId);

            // then
            ArgumentCaptor<FeedLike> likeCaptor = ArgumentCaptor.forClass(FeedLike.class);
            verify(feedLikeRepository).save(likeCaptor.capture());
            assertThat(likeCaptor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(likeCaptor.getValue().getUserId()).isEqualTo(liker);
            verify(eventPublisher).publishEvent(new FeedLikedEvent(feed, liker));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1));
        }

        @Test
        @DisplayName("이미 눌렀으면 다시 저장하지 않고 이벤트도 발행하지 않는다")
        void doesNotSaveNorPublishWhenAlreadyLiked() {
            // given
            feedVisible();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(true);

            // when
            feedService.likeFeed(liker, feedId);

            // then
            verify(feedLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void feedNotFoundAndNotSaved() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void feedNotFoundWhenBlockedWithAuthor() {
            feedVisible();
            given(blockRepository.existsBetween(liker, author)).willReturn(true);

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생하고 저장하지 않는다")
        void feedForbiddenWhenOthersPrivate() {
            given(feedRepository.findById(feedId))
                    .willReturn(Optional.of(FeedFixture.benchFeed(author, FeedVisibility.PRIVATE, false)));

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedLikeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("피드 좋아요를 취소할 때")
    class UnlikeFeed {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생하고 지우지 않는다")
        void feedNotFoundAndNotDeleted() {
            given(feedRepository.existsById(feedId)).willReturn(false);

            assertThatThrownBy(() -> feedService.unlikeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).deleteByFeedIdAndUserId(any(), any());
        }

        @Test
        @DisplayName("피드가 있으면 내 좋아요를 지우고 좋아요 수를 하나 줄이는 이벤트를 발행한다")
        void deletesMyLikeWhenFeedExists() {
            given(feedRepository.existsById(feedId)).willReturn(true);
            given(feedLikeRepository.deleteByFeedIdAndUserId(feedId, liker)).willReturn(1L);

            feedService.unlikeFeed(liker, feedId);

            verify(feedLikeRepository).deleteByFeedIdAndUserId(feedId, liker);
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1));
        }

        @Test
        @DisplayName("누른 적이 없어 지운 좋아요가 없으면 좋아요 수를 바꾸지 않는다")
        void doesNotPublishWhenNothingDeleted() {
            given(feedRepository.existsById(feedId)).willReturn(true);
            given(feedLikeRepository.deleteByFeedIdAndUserId(feedId, liker)).willReturn(0L);

            feedService.unlikeFeed(liker, feedId);

            verify(eventPublisher, never()).publishEvent(any());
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

            verify(feedFanOutOutboxRepository).save(argThat(outbox -> outbox.getFeedId().equals(feedId)));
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
        @DisplayName("피드가 있으면 피드를 지운다")
        void deletesFeedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.deleteFeed(workout.getId());

            verify(feedRepository).delete(feed);
        }

        @Test
        @DisplayName("삭제 예고 이벤트를 먼저 발행하고 댓글 좋아요·댓글·피드 좋아요를 지운 다음에 피드를 지우고 카드 캐시 무효화 이벤트를 발행한다")
        void deletesDependentsThenFeed() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.deleteFeed(workout.getId());

            InOrder order = inOrder(
                    eventPublisher, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 피드 삭제를 하지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedService.deleteFeed(workout.getId());

            verify(feedRepository, never()).delete(any());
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

            verify(feedCardRedisRepository).invalidateAll(feedIds);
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

            verify(feedAuthorRedisRepository).invalidate(userId);
        }
    }
}
