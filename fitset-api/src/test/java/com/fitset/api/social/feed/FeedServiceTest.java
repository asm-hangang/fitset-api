package com.fitset.api.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.feed.dto.FeedListResponse;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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

@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock FeedVisibilityService feedVisibilityService;
    @Mock UserReachabilityService userReachabilityService;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks FeedService feedService;

    private final UUID viewer = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    private void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void 좋아요_댓글_수는_기본으로_비어_있다() {
        lenient().when(feedLikeRepository.countAllByFeedIdIn(any())).thenReturn(new FeedCounts(List.of()));
        lenient().when(feedCommentRepository.countAllByFeedIdIn(any())).thenReturn(new FeedCounts(List.of()));
    }

    @Nested
    class 사용자는_나와_팔로우한_사람의_피드를_모아_볼_수_있다 {

        private final UUID followee = UUID.randomUUID();

        @BeforeEach
        void setUp() {
            종목_근육_매핑은_기본으로_비어_있다();
            좋아요_댓글_수는_기본으로_비어_있다();
        }

        private void 타임라인에_피드가_있다(boolean hasNext, Feed... feeds) {
            List<UUID> feedIds = List.of(feeds).stream().map(Feed::getId).toList();
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
            given(feedRepository.findTimelineIdPage(
                    viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), pageable))
                    .willReturn(new SliceImpl<>(feedIds, pageable, hasNext));
            given(feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds)).willReturn(List.of(feeds));
        }

        @Test
        void 피드가_없으면_빈_목록이다() {
            타임라인에_피드가_있다(false);

            FeedListResponse response = feedService.getFeeds(viewer, 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 다음_페이지_여부를_그대로_전달한다() {
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            타임라인에_피드가_있다(true, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            assertThat(feedService.getFeeds(viewer, 0, 20).hasNext()).isTrue();
        }

        @Test
        void 피드마다_좋아요_댓글_수와_내가_좋아요했는지를_붙인다() {
            // given
            Workout likedWorkout = FeedFixture.benchWorkout(followee);
            Workout untouchedWorkout = FeedFixture.benchWorkout(viewer);
            Feed likedFeed = FeedFixture.benchFeed(likedWorkout);
            Feed untouchedFeed = FeedFixture.benchFeed(untouchedWorkout);
            List<UUID> feedIds = List.of(likedFeed.getId(), untouchedFeed.getId());
            타임라인에_피드가_있다(false, likedFeed, untouchedFeed);
            given(workoutRepository.findAllByIdIn(List.of(likedWorkout.getId(), untouchedWorkout.getId())))
                    .willReturn(List.of(likedWorkout, untouchedWorkout));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee, viewer)))
                    .willReturn(List.of(UserProfileFixture.profile(followee), UserProfileFixture.profile(viewer)));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(likedFeed.getId(), 3))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(likedFeed.getId(), 2))));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(List.of(likedFeed.getId()));

            // when
            List<FeedListResponse.FeedResponse> items = feedService.getFeeds(viewer, 0, 20).items();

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
        void 작성자_프로필과_기록_요약을_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            타임라인에_피드가_있다(false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(new ExerciseMuscles(List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            // when
            FeedListResponse.FeedResponse item = feedService.getFeeds(viewer, 0, 20).items().getFirst();

            // then
            assertThat(item.author().userId()).isEqualTo(followee);
            assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(item.exerciseCount()).isEqualTo(1);
            assertThat(item.setCount()).isEqualTo(2);
            assertThat(item.primaryMuscles()).singleElement().satisfies(muscle -> {
                assertThat(muscle.muscleId()).isEqualTo(chestId);
                assertThat(muscle.activation()).isEqualTo(100);
            });
        }
    }

    @Nested
    class 사용자는_특정_사용자의_피드_목록을_볼_수_있다 {

        private final UUID author = UUID.randomUUID();

        @BeforeEach
        void setUp() {
            종목_근육_매핑은_기본으로_비어_있다();
            좋아요_댓글_수는_기본으로_비어_있다();
        }

        private void 작성자의_피드가_있다(UUID loginUserId, List<FeedVisibility> visibilities, boolean hasNext, Feed... feeds) {
            given(userReachabilityService.getReachableProfile(loginUserId, author)).willReturn(UserProfileFixture.profile(author));
            given(feedRepository.findPageByUserId(author, visibilities, pageable))
                    .willReturn(new SliceImpl<>(List.of(feeds), pageable, hasNext));
        }

        @Test
        void 피드가_없으면_빈_목록이다() {
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), false);

            FeedListResponse response = feedService.getUserFeeds(viewer, author, 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 남의_피드는_공개_피드만_조회하고_작성자_프로필을_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), true, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            FeedListResponse response = feedService.getUserFeeds(viewer, author, 0, 20);

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(feed.getId());
                assertThat(item.author().userId()).isEqualTo(author);
                assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            });
        }

        @Test
        void 본인이면_비공개_피드까지_조회한다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            작성자의_피드가_있다(author, List.of(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            FeedListResponse response = feedService.getUserFeeds(author, author, 0, 20);

            // then
            assertThat(response.items()).extracting(FeedListResponse.FeedResponse::id).containsExactly(feed.getId());
        }

        @Test
        void 피드마다_좋아요_댓글_수와_내가_좋아요했는지를_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            List<UUID> feedIds = List.of(feed.getId());
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 5))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 1))));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(feedIds);

            // when
            FeedListResponse.FeedResponse item = feedService.getUserFeeds(viewer, author, 0, 20).items().getFirst();

            // then
            assertThat(item.likeCount()).isEqualTo(5);
            assertThat(item.commentCount()).isEqualTo(1);
            assertThat(item.likedByMe()).isTrue();
        }
    }

    @Nested
    class 사용자는_보이는_피드에_좋아요를_누를_수_있다 {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

        private void 피드가_보인다() {
            given(feedVisibilityService.getVisibleFeed(liker, feedId)).willReturn(feed);
        }

        @Test
        void 처음_누르면_좋아요를_저장하고_이벤트를_발행한다() {
            // given
            피드가_보인다();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(false);

            // when
            feedService.likeFeed(liker, feedId);

            // then
            ArgumentCaptor<FeedLike> likeCaptor = ArgumentCaptor.forClass(FeedLike.class);
            verify(feedLikeRepository).save(likeCaptor.capture());
            assertThat(likeCaptor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(likeCaptor.getValue().getUserId()).isEqualTo(liker);
            verify(eventPublisher).publishEvent(new FeedLikedEvent(feed, liker));
        }

        @Test
        void 이미_눌렀으면_다시_저장하지_않고_이벤트도_발행하지_않는다() {
            // given
            피드가_보인다();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(true);

            // when
            feedService.likeFeed(liker, feedId);

            // then
            verify(feedLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(liker);

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드면_FEED_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND))
                    .given(feedVisibilityService).getVisibleFeed(liker, feedId);

            assertThatThrownBy(() -> feedService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_피드_좋아요를_취소할_수_있다 {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외이고_지우지_않는다() {
            given(feedRepository.existsById(feedId)).willReturn(false);

            assertThatThrownBy(() -> feedService.unlikeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).deleteByFeedIdAndUserId(any(), any());
        }

        @Test
        void 피드가_있으면_내_좋아요를_지운다() {
            given(feedRepository.existsById(feedId)).willReturn(true);

            feedService.unlikeFeed(liker, feedId);

            verify(feedLikeRepository).deleteByFeedIdAndUserId(feedId, liker);
        }
    }
}
