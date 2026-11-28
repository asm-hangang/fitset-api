package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("회원 서비스")
class MemberServiceTest {

    @Mock
    FollowRepository followRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    MemberService memberService;

    private final UUID me = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    @DisplayName("다른 사용자의 프로필을 조회할 때")
    class GetProfile {

        @Test
        @DisplayName("프로필과 운동 횟수·팔로우 수·내 팔로우 여부를 모아 준다")
        void assemblesProfileWorkoutCountFollowCountsAndFollowing() {
            // given
            UUID other = UUID.randomUUID();
            given(userProfileRepository.getByUserId(other))
                    .willReturn(UserProfileFixture.profileWithFollowers(other, "헬창", 12L));
            given(workoutRepository.findStartedAtByUserId(other))
                    .willReturn(List.of(Instant.parse("2026-06-17T09:00:00Z"), Instant.parse("2026-06-10T09:00:00Z")));
            given(followRepository.countByFollowerId(other)).willReturn(3L);
            given(followRepository.existsByFollowerIdAndFolloweeId(me, other)).willReturn(true);

            // when
            SocialProfileResponse response = memberService.getProfile(me, other);

            // then
            assertThat(response.userId()).isEqualTo(other);
            assertThat(response.nickname()).isEqualTo("헬창");
            assertThat(response.workoutCount()).isEqualTo(2L);
            assertThat(response.followerCount()).isEqualTo(12L);
            assertThat(response.followingCount()).isEqualTo(3L);
            assertThat(response.followedByMe()).isTrue();
        }

        @Test
        @DisplayName("나와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenBlocked() {
            UUID other = UUID.randomUUID();
            given(userProfileRepository.getByUserId(other)).willReturn(UserProfileFixture.profile(other));
            given(blockRepository.existsBetween(me, other)).willReturn(true);

            assertThatThrownBy(() -> memberService.getProfile(me, other))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("닉네임으로 사용자를 검색할 때")
    class GetUsers {

        @Test
        @DisplayName("앞뒤 공백을 지운 닉네임으로 검색하고 결과가 없으면 빈 목록을 돌려준다")
        void searchesTrimmedNicknameAndReturnsEmptyWhenNone() {
            // given
            given(userProfileRepository.findPageByNicknameStartingWith(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getUsers(me, "  헬창 ", PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("검색된 사용자마다 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesFollowerCountAndFollowing() {
            // given
            given(userProfileRepository.findPageByNicknameStartingWith(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(
                                    UserProfileFixture.profile(alice, "헬창러"),
                                    UserProfileFixture.profileWithFollowers(bob, "헬창왕", 7L)),
                            PageRequest.of(0, 20),
                            true));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            UserListResponse response = memberService.getUsers(me, "헬창", PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(
                            UserListResponse.UserResponse::userId,
                            UserListResponse.UserResponse::nickname,
                            UserListResponse.UserResponse::followerCount,
                            UserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(alice, "헬창러", 0L, true), tuple(bob, "헬창왕", 7L, false));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("추천 사용자 목록을 조회할 때")
    class GetRecommendedUsers {

        private final UUID popular = UUID.randomUUID();
        private final UUID newcomer = UUID.randomUUID();

        @Test
        @DisplayName("추천할 사용자가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoRecommendation() {
            // given
            given(userProfileRepository.findRecommendedPage(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("나와 이미 팔로우한 사용자와 차단 관계인 사용자를 빼고 고른다")
        void excludesMeFollowedAndBlocked() {
            // given
            UUID followee = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            given(followRepository.findFolloweeIdsByFollowerId(me)).willReturn(List.of(followee));
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(blocked, me)));
            given(userProfileRepository.findRecommendedPage(eq(Set.of(me, followee, blocked)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
        }

        @Test
        @DisplayName("리포지토리가 고른 팔로워 많은 순서를 그대로 유지하고 팔로우 여부는 모두 거짓이다")
        void keepsRepositoryOrderAndFollowingFalse() {
            // given
            given(userProfileRepository.findRecommendedPage(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(
                                    UserProfileFixture.profileWithFollowers(popular, "인기인", 120L),
                                    UserProfileFixture.profile(newcomer, "신입")),
                            PageRequest.of(0, 20),
                            true));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(
                            UserListResponse.UserResponse::userId,
                            UserListResponse.UserResponse::nickname,
                            UserListResponse.UserResponse::followerCount,
                            UserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(popular, "인기인", 120L, false), tuple(newcomer, "신입", 0L, false));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        private final UUID userId = UUID.randomUUID();

        @Test
        @DisplayName("소셜 데이터를 지우고 팔로우를 지우기 전에 팔로워 수를 줄인다")
        void deletesSocialDataAndSubtractsFollowerCountFirst() {
            memberService.deleteAllOf(userId);

            verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            InOrder followOrder = inOrder(userProfileRepository, followRepository);
            followOrder.verify(userProfileRepository).subtractFollowerCountOfFolloweesOf(userId);
            followOrder.verify(followRepository).deleteAllInvolvingUser(userId);
            verify(blockRepository).deleteAllInvolvingUser(userId);
            verify(feedRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("지운 피드의 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChanged() {
            List<UUID> feedIds = List.of(UUID.randomUUID());
            given(feedRepository.findIdsByUserId(userId)).willReturn(feedIds);

            memberService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(new FeedChangedEvent(feedIds));
        }

        @Test
        @DisplayName("남의 피드에 남긴 좋아요·댓글만큼 그 피드의 반응 수를 줄이는 이벤트를 발행한다")
        void publishesReactionDecrements() {
            UUID likedFeed = UUID.randomUUID();
            UUID commentedFeed = UUID.randomUUID();
            given(feedLikeRepository.findFeedIdsLikedBy(userId)).willReturn(List.of(likedFeed));
            given(feedCommentRepository.countAllByUserIdGroupByFeedId(userId))
                    .willReturn(List.of(new FeedCount(commentedFeed, 3)));

            memberService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(likedFeed, FeedReaction.LIKE, -1));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(commentedFeed, FeedReaction.COMMENT, -3));
        }
    }
}
