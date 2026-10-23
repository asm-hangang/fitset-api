package com.fitset.auth.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.UserRepository;
import com.fitset.fixture.auth.ConsentFixture;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserRegistrarTest {

    @Mock
    UserRepository userRepository;

    @Mock
    ConsentRecorder consentRecorder;

    @InjectMocks
    UserRegistrar userRegistrar;

    @Nested
    class 처음_보는_소셜_계정은_동의해야_가입된다 {

        @Test
        void 동의가_없으면_CONSENT_REQUIRED_예외이고_가입시키지_않는다() {
            // given
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                    .willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> userRegistrar.findOrRegister(
                    AuthProvider.KAKAO, "kakao-123", "user@example.com", null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);

            verify(userRepository, never()).save(any());
        }

        @Test
        void 동의가_있으면_가입시키고_동의를_기록한다() {
            // given
            UUID userId = UUID.randomUUID();
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                    .willReturn(Optional.empty());
            given(userRepository.save(any())).willAnswer(invocation -> {
                SocialUser user = invocation.getArgument(0);
                ReflectionTestUtils.setField(user, "id", userId);
                return user;
            });

            // when
            RegisteredUser registered = userRegistrar.findOrRegister(
                    AuthProvider.KAKAO, "kakao-123", "user@example.com", ConsentFixture.allAgreed());

            // then
            assertThat(registered.isNew()).isTrue();
            assertThat(registered.user().getEmail()).isEqualTo("user@example.com");
            verify(consentRecorder).record(userId, ConsentFixture.allAgreed());
        }

        @Test
        void 이미_가입한_계정이면_동의_없이도_찾아_돌려준다() {
            // given
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                    .willReturn(Optional.of(user));

            // when
            RegisteredUser registered = userRegistrar.findOrRegister(
                    AuthProvider.KAKAO, "kakao-123", "user@example.com", null);

            // then
            assertThat(registered.isNew()).isFalse();
            assertThat(registered.user()).isSameAs(user);
            verify(userRepository, never()).save(any());
            verify(consentRecorder, never()).record(any(), any());
        }
    }
}
