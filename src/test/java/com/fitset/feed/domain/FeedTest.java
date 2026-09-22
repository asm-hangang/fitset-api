package com.fitset.feed.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.fixture.feed.FeedFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FeedTest {

    private Workout 기록(Instant startedAt) {
        return WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID(), startedAt, startedAt.plusSeconds(3600))
                .toWorkout(UUID.randomUUID());
    }

    @Nested
    class 피드는_공유_시점의_운동_기록을_복사한다 {

        @Test
        void 시작_시각_지속_시간_총_중량_근육을_그대로_갖는다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            Feed feed = FeedFixture.benchFeed(userId);

            // then
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
            assertThat(feed.getActiveDuration()).isEqualTo(WorkoutFixture.ACTIVE_DURATION_SECONDS);
            assertThat(feed.getTotalVolume()).isEqualByComparingTo(new BigDecimal("1080.00"));
            assertThat(feed.primaryMuscles()).extracting(FeedMuscle::getName).containsExactly("가슴");
            assertThat(feed.secondaryMuscles()).extracting(FeedMuscle::getName).containsExactly("삼두");
        }
    }

    @Nested
    class 제목은_요일_시간대_주동근육으로_만든다 {

        @ParameterizedTest
        @CsvSource({
                "2026-07-02T18:30:00Z, 금요일 새벽 가슴·삼두 운동",
                "2026-07-03T00:00:00Z, 금요일 아침 가슴·삼두 운동",
                "2026-07-03T03:00:00Z, 금요일 오후 가슴·삼두 운동",
                "2026-07-03T09:00:00Z, 금요일 저녁 가슴·삼두 운동",
                "2026-07-03T13:30:00Z, 금요일 밤 가슴·삼두 운동",
                "2026-07-04T22:00:00Z, 일요일 아침 가슴·삼두 운동",
        })
        void KST_기준_요일과_시간대를_붙인다(String startedAt, String expected) {
            List<Muscle> primary = List.of(MuscleFixture.chestEntity(), MuscleFixture.tricepsEntity());

            Feed feed = new Feed(기록(Instant.parse(startedAt)), primary, List.of());

            assertThat(feed.getTitle()).isEqualTo(expected);
        }

        @Test
        void 주동_근육이_없으면_근육_없이_만든다() {
            Feed feed = new Feed(기록(Instant.parse("2026-07-03T09:00:00Z")), List.of(), List.of());

            assertThat(feed.getTitle()).isEqualTo("금요일 저녁 운동");
        }
    }

    @Nested
    class 사용자는_본인_피드만_삭제할_수_있다 {

        @Test
        void 소유자가_아니면_FEED_FORBIDDEN_예외() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

            assertThatThrownBy(() -> feed.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);

            assertThatCode(() -> feed.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 사용자는_피드에_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 같은_사람이_두_번_눌러도_하나만_남는다() {
            UUID userId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

            feed.like(userId);
            feed.like(userId);

            assertThat(feed.isLikedBy(userId)).isTrue();
            assertThat(feed.likeCount()).isEqualTo(1);
        }

        @Test
        void 취소하면_그_사람의_좋아요만_사라진다() {
            UUID userId = UUID.randomUUID();
            UUID otherId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            feed.like(userId);
            feed.like(otherId);

            feed.unlike(userId);

            assertThat(feed.isLikedBy(userId)).isFalse();
            assertThat(feed.isLikedBy(otherId)).isTrue();
        }

        @Test
        void 최근_좋아요는_가장_나중에_누른_세_명까지다() {
            // given
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            UUID third = UUID.randomUUID();
            UUID fourth = UUID.randomUUID();
            feed.like(first);
            feed.like(second);
            feed.like(third);
            feed.like(fourth);

            // when & then
            assertThat(feed.recentLikerUserIds()).containsExactly(fourth, third, second);
        }
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 댓글_작성자는_삭제할_수_있다() {
            UUID commenterId = UUID.randomUUID();
            FeedComment comment = FeedFixture.benchFeed(UUID.randomUUID()).addComment(commenterId, "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(commenterId)).doesNotThrowAnyException();
        }

        @Test
        void 피드_작성자도_삭제할_수_있다() {
            UUID ownerId = UUID.randomUUID();
            FeedComment comment = FeedFixture.benchFeed(ownerId).addComment(UUID.randomUUID(), "좋아요");

            assertThatCode(() -> comment.verifyRemovableBy(ownerId)).doesNotThrowAnyException();
        }

        @Test
        void 제3자면_COMMENT_FORBIDDEN_예외() {
            FeedComment comment = FeedFixture.benchFeed(UUID.randomUUID()).addComment(UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> comment.verifyRemovableBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_FORBIDDEN);
        }

        @Test
        void 피드에_없는_댓글이면_COMMENT_NOT_FOUND_예외() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);
            feed.addComment(UUID.randomUUID(), "좋아요");

            assertThatThrownBy(() -> feed.removeComment(UUID.randomUUID(), ownerId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }
    }

    @Nested
    class 피드는_참여자를_안다 {

        @Test
        void 참여자는_작성자_댓글_작성자_최근_좋아요_누른_사람이다() {
            // given
            UUID ownerId = UUID.randomUUID();
            UUID commenterId = UUID.randomUUID();
            UUID likerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);
            feed.addComment(commenterId, "1");
            feed.addComment(ownerId, "2");
            feed.like(likerId);

            // when & then
            assertThat(feed.participantUserIds()).containsExactlyInAnyOrder(ownerId, commenterId, likerId);
            assertThat(feed.commentCount()).isEqualTo(2);
        }
    }
}
