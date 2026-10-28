package com.fitset.admin.user.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminGetUserUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock FeedRepository feedRepository;
    @Mock FollowRepository followRepository;
    @Mock ReportRepository reportRepository;
    @InjectMocks AdminGetUserUseCase adminGetUserUseCase;

    private final UUID userId = UUID.randomUUID();

    private void 사용자가_있다() {
        SocialUser user = UserFixture.userEntity("tester@fitset.app");
        ReflectionTestUtils.setField(user, "id", userId);
        given(userRepository.findById(userId)).willReturn(Optional.of(user));
    }

    @Nested
    class 관리자는_사용자_상세를_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminGetUserUseCase.execute(new AdminGetUserUseCase.Input(userId)))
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
            AdminGetUserUseCase.Output output = adminGetUserUseCase.execute(new AdminGetUserUseCase.Input(userId));

            // then
            assertThat(output.id()).isEqualTo(userId);
            assertThat(output.provider()).isEqualTo(AuthProvider.KAKAO);
            assertThat(output.email()).isEqualTo("tester@fitset.app");
            assertThat(output.profile().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(output.workoutCount()).isEqualTo(12L);
            assertThat(output.feedCount()).isEqualTo(5L);
            assertThat(output.followerCount()).isEqualTo(30L);
            assertThat(output.followingCount()).isEqualTo(7L);
            assertThat(output.reportedCount()).isEqualTo(2L);
        }

        @Test
        void 프로필이_없으면_프로필은_비어_있다() {
            사용자가_있다();
            given(userProfileRepository.findByUserId(userId)).willReturn(Optional.empty());

            AdminGetUserUseCase.Output output = adminGetUserUseCase.execute(new AdminGetUserUseCase.Input(userId));

            assertThat(output.profile()).isNull();
        }
    }
}
