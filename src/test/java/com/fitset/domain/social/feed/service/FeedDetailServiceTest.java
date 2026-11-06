package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedReactionCounts;
import com.fitset.domain.social.feed.domain.FeedSharing;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.member.UserReachabilityReader;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.training.workout.service.WorkoutDetailReader;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.training.workout.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.List;
import java.util.Map;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 상세 서비스")
class FeedDetailServiceTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock BlockRepository blockRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock FeedReactionCountReader feedReactionCountReader;
    @Mock UserReachabilityReader userReachabilityReader;
    @Mock WorkoutDetailReader workoutDetailReader;
    @InjectMocks FeedDetailService feedDetailService;

    private void exerciseMusclesEmptyByDefault() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void countsEmptyByDefault() {
        lenient().when(feedReactionCountReader.read(any())).thenReturn(new FeedReactionCounts(Map.of()));
    }

    @Nested
    @DisplayName("운동 기록 상세를 조회할 때")
    class GetWorkout {

        private final UUID owner = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final UUID workoutId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());

        @BeforeEach
        void setUp() {
            exerciseMusclesEmptyByDefault();
            countsEmptyByDefault();
        }

        private WorkoutDetailResponse getWorkout(UUID loginUserId) {
            return feedDetailService.getWorkout(loginUserId, workoutId);
        }

        private WorkoutDetailResponse.FeedResponse feedReadBy(UUID loginUserId) {
            getWorkout(loginUserId);
            ArgumentCaptor<WorkoutDetailResponse.FeedResponse> feed = ArgumentCaptor.forClass(WorkoutDetailResponse.FeedResponse.class);
            verify(workoutDetailReader).read(eq(workout), anyBoolean(), anyBoolean(), feed.capture(), eq(loginUserId));

            return feed.getValue();
        }

        private void workoutExists() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));
        }

        private void noFeed() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
        }

        private Feed feedExists(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            return feed;
        }

        private void authorProfileExists() {
            given(userProfileRepository.findAllByUserIdIn(Set.of(owner)))
                    .willReturn(List.of(UserProfileFixture.profile(owner)));
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenWorkoutMissing() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> getWorkout(owner))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("피드가 없는 기록을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsWithoutFeed() {
            workoutExists();
            noFeed();

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        @DisplayName("피드가 없는 자기 기록이면 아무것도 숨기지 않고 피드 없이 돌려준다")
        void returnsNothingHiddenWithoutFeedToOwner() {
            workoutExists();
            noFeed();

            getWorkout(owner);

            verify(workoutDetailReader).read(workout, false, false, null, owner);
        }

        @Test
        @DisplayName("공개 피드면 남도 볼 수 있고 피드가 함께 온다")
        void strangerSeesFeedWhenPublic() {
            workoutExists();
            Feed feed = feedExists(FeedVisibility.PUBLIC, false, false);
            authorProfileExists();

            WorkoutDetailResponse.FeedResponse response = feedReadBy(stranger);

            assertThat(response.id()).isEqualTo(feed.getId());
            assertThat(response.author().userId()).isEqualTo(owner);
            assertThat(response.likedByMe()).isFalse();
            assertThat(response.comments()).isEmpty();
        }

        @Test
        @DisplayName("비공개 피드를 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
        void feedForbiddenWhenStrangerViewsPrivate() {
            workoutExists();
            feedExists(FeedVisibility.PRIVATE, false, false);

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenBlocked() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, false, false);
            given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 숨김으로 표시한다")
        void marksHiddenForStranger() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);
            authorProfileExists();

            getWorkout(stranger);

            verify(workoutDetailReader).read(eq(workout), eq(true), eq(true), any(), eq(stranger));
        }

        @Test
        @DisplayName("소유자에게는 숨긴 피드도 숨김으로 표시하지 않는다")
        void marksNothingHiddenForOwner() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);
            authorProfileExists();

            getWorkout(owner);

            verify(workoutDetailReader).read(eq(workout), eq(false), eq(false), any(), eq(owner));
        }
    }
}
