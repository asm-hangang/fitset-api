package com.fitset.admin.social.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.admin.fixture.social.FeedFixture;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class AdminGetLatestFeedsUseCaseTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks AdminGetLatestFeedsUseCase adminGetLatestFeedsUseCase;

    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();
    private final AdminGetLatestFeedsUseCase.Input input = new AdminGetLatestFeedsUseCase.Input(0, 20);

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    @Nested
    class 관리자는_최신_피드를_볼_수_있다 {

        @Test
        void 피드가_없으면_빈_목록이다() {
            given(feedRepository.findLatestPage(pageable)).willReturn(new SliceImpl<>(List.of(), pageable, false));

            AdminGetLatestFeedsUseCase.Output output = adminGetLatestFeedsUseCase.execute(input);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 피드마다_작성자_닉네임과_좋아요_댓글_수를_붙이고_다음_페이지_여부를_전달한다() {
            // given
            UUID author = UUID.randomUUID();
            Workout popularWorkout = FeedFixture.benchWorkout(author);
            Workout quietWorkout = FeedFixture.benchWorkout(author);
            Feed popularFeed = FeedFixture.benchFeed(popularWorkout);
            Feed quietFeed = FeedFixture.benchFeed(quietWorkout);
            List<UUID> feedIds = List.of(popularFeed.getId(), quietFeed.getId());
            given(feedRepository.findLatestPage(pageable))
                    .willReturn(new SliceImpl<>(List.of(popularFeed, quietFeed), pageable, true));
            given(workoutRepository.findAllByIdIn(List.of(popularWorkout.getId(), quietWorkout.getId())))
                    .willReturn(List.of(popularWorkout, quietWorkout));
            given(userProfileRepository.findAllByUserIdIn(List.of(author, author)))
                    .willReturn(List.of(UserProfileFixture.profile(author)));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 7))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 4))));

            // when
            AdminGetLatestFeedsUseCase.Output output = adminGetLatestFeedsUseCase.execute(input);

            // then
            assertThat(output.hasNext()).isTrue();
            assertThat(output.items()).extracting(AdminGetLatestFeedsUseCase.Output.Feed::id).containsExactly(popularFeed.getId(), quietFeed.getId());
            assertThat(output.items()).allSatisfy(item -> {
                assertThat(item.userId()).isEqualTo(author);
                assertThat(item.nickname()).isEqualTo(UserProfileFixture.NICKNAME);
                assertThat(item.visibility()).isEqualTo(FeedVisibility.PUBLIC);
                assertThat(item.title()).isEqualTo("금요일 저녁 운동");
            });
            assertThat(output.items().get(0).likeCount()).isEqualTo(7);
            assertThat(output.items().get(0).commentCount()).isEqualTo(4);
            assertThat(output.items().get(1).likeCount()).isZero();
            assertThat(output.items().get(1).commentCount()).isZero();
        }
    }
}
