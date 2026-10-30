package com.fitset.api.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.social.member.dto.SocialProfileResponse;
import com.fitset.api.social.member.dto.UserListResponse;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowerCount;
import com.fitset.core.domain.social.follow.FollowerCounts;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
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
    class 사용자는_다른_사용자의_프로필을_볼_수_있다 {

        @Test
        void 프로필과_운동_횟수_팔로우_수_내_팔로우_여부를_모아_준다() {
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
    class 사용자는_닉네임으로_다른_사용자를_검색할_수_있다 {

        @Test
        void 앞뒤_공백을_지운_닉네임으로_검색하고_결과가_없으면_빈_목록() {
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
        void 검색된_사용자마다_팔로워_수와_내가_팔로우_중인지를_붙인다() {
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
    class 사용자는_추천_사용자_목록을_볼_수_있다 {

        private final UUID popular = UUID.randomUUID();
        private final UUID newcomer = UUID.randomUUID();

        @Test
        void 추천할_사용자가_없으면_빈_목록() {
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
        void 나와_이미_팔로우한_사용자와_차단_관계인_사용자를_빼고_고른다() {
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
        void 리포지토리가_고른_팔로워_많은_순서를_그대로_유지하고_팔로우_여부는_모두_거짓() {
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
