package com.fitset.domain.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.dto.SocialProfileResponse;
import com.fitset.api.dto.UserListResponse;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.FollowerCount;
import com.fitset.domain.social.follow.FollowerCounts;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("회원 서비스")
class MemberServiceTest {

    @Mock FollowRepository followRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks MemberService memberService;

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
            given(userReachabilityService.getReachableProfile(me, other))
                    .willReturn(UserProfileFixture.profile(other, "헬창"));
            given(workoutRepository.findStartedAtByUserId(other))
                    .willReturn(List.of(Instant.parse("2026-06-17T09:00:00Z"), Instant.parse("2026-06-10T09:00:00Z")));
            given(followRepository.countByFolloweeId(other)).willReturn(12L);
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
    }

    @Nested
    @DisplayName("닉네임으로 사용자를 검색할 때")
    class GetUsers {

        @Test
        @DisplayName("앞뒤 공백을 지운 닉네임으로 검색하고 결과가 없으면 빈 목록을 돌려준다")
        void searchesTrimmedNicknameAndReturnsEmptyWhenNone() {
            // given
            given(userProfileRepository.findPageByNicknameContaining(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getUsers(me, "  헬창 ", 0, 20);

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("검색된 사용자마다 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesFollowerCountAndFollowing() {
            // given
            given(userProfileRepository.findPageByNicknameContaining(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(UserProfileFixture.profile(alice, "헬창러"), UserProfileFixture.profile(bob, "헬창왕")),
                            PageRequest.of(0, 20), true));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(bob, 7L))));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            UserListResponse response = memberService.getUsers(me, "헬창", 0, 20);

            // then
            assertThat(response.items())
                    .extracting(UserListResponse.UserResponse::userId, UserListResponse.UserResponse::nickname,
                            UserListResponse.UserResponse::followerCount, UserListResponse.UserResponse::followedByMe)
                    .containsExactly(
                            tuple(alice, "헬창러", 0L, true),
                            tuple(bob, "헬창왕", 7L, false));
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
            given(followRepository.findRecommendedUserIds(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, 0, 20);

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
            given(userReachabilityService.findUnreachableUserIds(me)).willReturn(List.of(blocked));
            given(followRepository.findRecommendedUserIds(eq(Set.of(me, followee, blocked)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, 0, 20);

            // then
            assertThat(response.items()).isEmpty();
        }

        @Test
        @DisplayName("리포지토리가 고른 팔로워 많은 순서를 그대로 유지하고 팔로우 여부는 모두 거짓이다")
        void keepsRepositoryOrderAndFollowingFalse() {
            // given
            given(followRepository.findRecommendedUserIds(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(List.of(popular, newcomer), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(popular, newcomer)))
                    .willReturn(List.of(UserProfileFixture.profile(newcomer, "신입"), UserProfileFixture.profile(popular, "인기인")));
            given(followRepository.countFollowersByUserIdIn(List.of(popular, newcomer)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(popular, 120L))));

            // when
            UserListResponse response = memberService.getRecommendedUsers(me, 0, 20);

            // then
            assertThat(response.items())
                    .extracting(UserListResponse.UserResponse::userId, UserListResponse.UserResponse::nickname,
                            UserListResponse.UserResponse::followerCount, UserListResponse.UserResponse::followedByMe)
                    .containsExactly(
                            tuple(popular, "인기인", 120L, false),
                            tuple(newcomer, "신입", 0L, false));
            assertThat(response.hasNext()).isTrue();
        }
    }
}
