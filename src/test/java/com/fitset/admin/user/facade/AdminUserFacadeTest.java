package com.fitset.admin.user.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.user.dto.UserDetailResponse;
import com.fitset.admin.user.dto.UserListResponse;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.util.List;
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
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 사용자 파사드")
class AdminUserFacadeTest {

    @Mock
    AccountService accountService;

    @Mock
    ProfileService profileService;

    @Mock
    WorkoutService workoutService;

    @Mock
    FeedService feedService;

    @Mock
    FollowService followService;

    @Mock
    ReportService reportService;

    @InjectMocks
    AdminUserFacade adminUserFacade;

    private SocialUser userOf(UUID userId, String email) {
        SocialUser user = UserFixture.userEntity(email);
        ReflectionTestUtils.setField(user, "id", userId);

        return user;
    }

    @Nested
    @DisplayName("사용자 목록을 조회할 때")
    class GetUsers {

        @Test
        @DisplayName("프로필이 있는 사용자는 닉네임이 붙고 없는 사용자는 비어 있다")
        void attachesNicknameOnlyWhenProfileExists() {
            UUID withProfile = UUID.randomUUID();
            UUID withoutProfile = UUID.randomUUID();
            PageQuery pageQuery = PageQuery.of(0, 20);
            given(accountService.getUserPage(null, pageQuery))
                    .willReturn(new SliceImpl<>(
                            List.of(userOf(withProfile, "a@fitset.app"), userOf(withoutProfile, "b@fitset.app")),
                            PageRequest.of(0, 20),
                            true));
            given(profileService.getProfilesByUserIds(List.of(withProfile, withoutProfile)))
                    .willReturn(List.of(UserProfileFixture.profile(withProfile, "헬창러")));

            UserListResponse response = adminUserFacade.getUsers(null, pageQuery);

            assertThat(response.items())
                    .extracting(UserListResponse.UserResponse::id)
                    .containsExactly(withProfile, withoutProfile);
            assertThat(response.items())
                    .extracting(UserListResponse.UserResponse::nickname)
                    .containsExactly("헬창러", null);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("조회된 사용자가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoUser() {
            given(accountService.getUserPage(any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));
            given(profileService.getProfilesByUserIds(List.of())).willReturn(List.of());

            UserListResponse response = adminUserFacade.getUsers("없는", PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }
    }

    @Nested
    @DisplayName("사용자 상세를 조회할 때")
    class GetUser {

        private final UUID userId = UUID.randomUUID();

        @Test
        @DisplayName("계정 정보에 프로필과 활동 집계가 붙는다")
        void attachesProfileAndActivityCounts() {
            given(accountService.getById(userId)).willReturn(userOf(userId, "tester@fitset.app"));
            given(profileService.findByUserId(userId)).willReturn(UserProfileFixture.profile(userId));
            given(workoutService.countByUserId(userId)).willReturn(12L);
            given(feedService.countByUserId(userId)).willReturn(5L);
            given(followService.countFollowers(userId)).willReturn(30L);
            given(followService.countFollowing(userId)).willReturn(7L);
            given(reportService.countByTargetUserId(userId)).willReturn(2L);

            UserDetailResponse response = adminUserFacade.getUser(userId);

            assertThat(response.id()).isEqualTo(userId);
            assertThat(response.provider()).isEqualTo(AuthProvider.KAKAO);
            assertThat(response.email()).isEqualTo("tester@fitset.app");
            assertThat(response.profile().nickname()).isEqualTo(UserProfileFixture.nicknameOf(userId));
            assertThat(response.workoutCount()).isEqualTo(12L);
            assertThat(response.feedCount()).isEqualTo(5L);
            assertThat(response.followerCount()).isEqualTo(30L);
            assertThat(response.followingCount()).isEqualTo(7L);
            assertThat(response.reportedCount()).isEqualTo(2L);
        }

        @Test
        @DisplayName("프로필이 없으면 프로필은 비어 있다")
        void emptyProfileWhenMissing() {
            given(accountService.getById(userId)).willReturn(userOf(userId, "tester@fitset.app"));
            given(profileService.findByUserId(userId)).willReturn(null);

            UserDetailResponse response = adminUserFacade.getUser(userId);

            assertThat(response.profile()).isNull();
        }
    }
}
