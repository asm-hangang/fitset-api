package com.fitset.admin.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.user.dto.UserDetailResponse;
import com.fitset.admin.user.dto.UserListResponse;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
class AdminUserServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock FeedRepository feedRepository;
    @Mock FollowRepository followRepository;
    @Mock ReportRepository reportRepository;
    @InjectMocks AdminUserService adminUserService;

    private SocialUser 사용자(UUID userId, String email) {
        SocialUser user = UserFixture.userEntity(email);
        ReflectionTestUtils.setField(user, "id", userId);

        return user;
    }

    @Nested
    class 관리자는_사용자_목록을_조회할_수_있다 {

        @Test
        void 프로필이_있는_사용자는_닉네임이_붙고_없는_사용자는_비어_있다() {
            // given
            UUID withProfile = UUID.randomUUID();
            UUID withoutProfile = UUID.randomUUID();
            given(userRepository.findPageByKeyword(null, PageRequest.of(0, 20))).willReturn(new SliceImpl<>(
                    List.of(사용자(withProfile, "a@fitset.app"), 사용자(withoutProfile, "b@fitset.app")),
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
        void 조회된_사용자가_없으면_빈_목록이다() {
            given(userRepository.findPageByKeyword(any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of())).willReturn(List.of());

            UserListResponse response = adminUserService.getUsers("없는", 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> adminUserService.getUsers(null, 0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 관리자는_사용자_상세를_조회할_수_있다 {

        private final UUID userId = UUID.randomUUID();

        private void 사용자가_있다() {
            given(userRepository.findById(userId)).willReturn(Optional.of(사용자(userId, "tester@fitset.app")));
        }

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUserService.getUser(userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 계정_정보에_프로필과_활동_집계가_붙는다() {
            // given
            사용자가_있다();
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
            assertThat(response.profile().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(response.workoutCount()).isEqualTo(12L);
            assertThat(response.feedCount()).isEqualTo(5L);
            assertThat(response.followerCount()).isEqualTo(30L);
            assertThat(response.followingCount()).isEqualTo(7L);
            assertThat(response.reportedCount()).isEqualTo(2L);
        }

        @Test
        void 프로필이_없으면_프로필은_비어_있다() {
            사용자가_있다();
            given(userProfileRepository.findByUserId(userId)).willReturn(Optional.empty());

            UserDetailResponse response = adminUserService.getUser(userId);

            assertThat(response.profile()).isNull();
        }
    }
}
