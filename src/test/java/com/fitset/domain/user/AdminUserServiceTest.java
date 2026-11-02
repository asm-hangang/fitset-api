package com.fitset.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.dto.UserDetailResponse;
import com.fitset.admin.dto.UserListResponse;
import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.domain.auth.account.SocialUser;
import com.fitset.domain.auth.account.UserRepository;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 사용자 서비스")
class AdminUserServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock FeedRepository feedRepository;
    @Mock FollowRepository followRepository;
    @Mock ReportRepository reportRepository;
    @InjectMocks AdminUserService adminUserService;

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
            // given
            UUID withProfile = UUID.randomUUID();
            UUID withoutProfile = UUID.randomUUID();
            given(userRepository.findPageByKeyword(null, PageRequest.of(0, 20))).willReturn(new SliceImpl<>(
                    List.of(userOf(withProfile, "a@fitset.app"), userOf(withoutProfile, "b@fitset.app")),
                    PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(withProfile, withoutProfile)))
                    .willReturn(List.of(UserProfileFixture.profile(withProfile, "헬창러")));

            // when
            UserListResponse response = adminUserService.getUsers(null, 0, 20);

            // then
            assertThat(response.items()).extracting(UserListResponse.UserResponse::id)
                    .containsExactly(withProfile, withoutProfile);
            assertThat(response.items()).extracting(UserListResponse.UserResponse::nickname)
                    .containsExactly("헬창러", null);
            assertThat(response.items()).extracting(UserListResponse.UserResponse::email)
                    .containsExactly("a@fitset.app", "b@fitset.app");
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("조회된 사용자가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoUser() {
            given(userRepository.findPageByKeyword(any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of())).willReturn(List.of());

            UserListResponse response = adminUserService.getUsers("없는", 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("페이지 크기가 범위를 벗어나면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitOutOfRange() {
            assertThatThrownBy(() -> adminUserService.getUsers(null, 0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("사용자 상세를 조회할 때")
    class GetUser {

        private final UUID userId = UUID.randomUUID();

        private void userExists() {
            given(userRepository.findById(userId)).willReturn(Optional.of(userOf(userId, "tester@fitset.app")));
        }

        @Test
        @DisplayName("존재하지 않는 사용자면 USER_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUserService.getUser(userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        @DisplayName("계정 정보에 프로필과 활동 집계가 붙는다")
        void attachesProfileAndActivityCounts() {
            // given
            userExists();
            given(userProfileRepository.findByUserId(userId)).willReturn(Optional.of(UserProfileFixture.profile(userId)));
            given(workoutRepository.countByUserIdAndDeletedAtIsNull(userId)).willReturn(12L);
            given(feedRepository.countByUserId(userId)).willReturn(5L);
            given(followRepository.countByFolloweeId(userId)).willReturn(30L);
            given(followRepository.countByFollowerId(userId)).willReturn(7L);
            given(reportRepository.countByTargetUserId(userId)).willReturn(2L);

            // when
            UserDetailResponse response = adminUserService.getUser(userId);

            // then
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
            userExists();
            given(userProfileRepository.findByUserId(userId)).willReturn(Optional.empty());

            UserDetailResponse response = adminUserService.getUser(userId);

            assertThat(response.profile()).isNull();
        }
    }
}
