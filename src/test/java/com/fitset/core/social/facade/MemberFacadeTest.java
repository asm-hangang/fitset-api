package com.fitset.core.social.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;

import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.core.social.service.MemberService;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("회원 파사드")
class MemberFacadeTest {

    @Mock
    MemberService memberService;

    @Mock
    ProfileService profileService;

    @Mock
    WorkoutService workoutService;

    @InjectMocks
    MemberFacade memberFacade;

    private final UUID me = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    @DisplayName("다른 사용자의 프로필을 조회할 때")
    class GetProfile {

        @Test
        @DisplayName("프로필과 운동 횟수·팔로우 수·내 팔로우 여부를 모아 준다")
        void assemblesProfileWorkoutCountFollowCountsAndFollowing() {
            UUID other = UUID.randomUUID();
            given(profileService.getByUserId(other))
                    .willReturn(UserProfileFixture.profileWithFollowers(other, "헬창", 12L));
            given(workoutService.getStartedAtsByUserId(other))
                    .willReturn(List.of(Instant.parse("2026-06-17T09:00:00Z"), Instant.parse("2026-06-10T09:00:00Z")));
            given(memberService.countFollowing(other)).willReturn(3L);
            given(memberService.isFollowing(me, other)).willReturn(true);

            SocialProfileResponse response = memberFacade.getProfile(me, other);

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
        @DisplayName("앞뒤 공백을 지운 닉네임으로 검색하고 팔로워 수와 내 팔로우 여부를 붙인다")
        void searchesTrimmedNicknameAndAttachesFollowing() {
            PageQuery pageQuery = PageQuery.of(0, 20);
            given(memberService.getUnreachableUserIds(me)).willReturn(List.of());
            given(profileService.findPageByNicknameStartingWith("헬창", me, List.of(), pageQuery))
                    .willReturn(new SliceImpl<>(
                            List.of(
                                    UserProfileFixture.profile(alice, "헬창러"),
                                    UserProfileFixture.profileWithFollowers(bob, "헬창왕", 7L)),
                            PageRequest.of(0, 20),
                            true));
            given(memberService.getFollowedUserIds(me, List.of(alice, bob))).willReturn(List.of(alice));

            UserListResponse response = memberFacade.getUsers(me, "  헬창 ", pageQuery);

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

        @Test
        @DisplayName("제외 대상을 빼고 추천 목록을 조회하며 팔로우 여부는 모두 거짓이다")
        void queriesRecommendationsExcludingUsers() {
            UUID popular = UUID.randomUUID();
            UUID newcomer = UUID.randomUUID();
            PageQuery pageQuery = PageQuery.of(0, 20);
            given(memberService.getRecommendationExcludedUserIds(me)).willReturn(Set.of(me));
            given(profileService.findRecommendedPage(Set.of(me), pageQuery))
                    .willReturn(new SliceImpl<>(
                            List.of(
                                    UserProfileFixture.profileWithFollowers(popular, "인기인", 120L),
                                    UserProfileFixture.profile(newcomer, "신입")),
                            PageRequest.of(0, 20),
                            true));

            UserListResponse response = memberFacade.getRecommendedUsers(me, pageQuery);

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
    @DisplayName("탈퇴 이벤트를 처리할 때")
    class DeleteAllOf {

        @Test
        @DisplayName("소셜 데이터를 지우기 전에 팔로이들의 팔로워 수를 먼저 줄인다")
        void subtractsFollowerCountBeforeDeletingSocialData() {
            UUID userId = UUID.randomUUID();

            memberFacade.deleteAllOf(userId);

            InOrder order = inOrder(profileService, memberService);
            order.verify(profileService).subtractFollowerCountOfFolloweesOf(userId);
            order.verify(memberService).deleteAllOf(userId);
        }
    }
}
