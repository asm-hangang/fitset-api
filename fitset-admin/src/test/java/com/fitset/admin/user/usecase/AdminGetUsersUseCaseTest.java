package com.fitset.admin.user.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.user.usecase.output.UserSummaryOutput;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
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
class AdminGetUsersUseCaseTest {

    @Mock UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks AdminGetUsersUseCase adminGetUsersUseCase;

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
            AdminGetUsersUseCase.Output output = adminGetUsersUseCase.execute(new AdminGetUsersUseCase.Input(null, 0, 20));

            // then
            assertThat(output.items()).extracting(UserSummaryOutput::id).containsExactly(withProfile, withoutProfile);
            assertThat(output.items()).extracting(UserSummaryOutput::nickname).containsExactly("헬창러", null);
            assertThat(output.items()).extracting(UserSummaryOutput::email).containsExactly("a@fitset.app", "b@fitset.app");
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void 조회된_사용자가_없으면_빈_목록이다() {
            given(userRepository.findPageByKeyword(any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of())).willReturn(List.of());

            AdminGetUsersUseCase.Output output = adminGetUsersUseCase.execute(new AdminGetUsersUseCase.Input("없는", 0, 20));

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> adminGetUsersUseCase.execute(new AdminGetUsersUseCase.Input(null, 0, 101)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
