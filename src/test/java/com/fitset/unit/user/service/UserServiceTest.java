package com.fitset.unit.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.fitset.user.domain.User;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.repository.UserRepository;
import com.fitset.user.service.UserService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    @Mock
    UserRepository userRepository;

    @InjectMocks
    UserService userService;

    @Nested
    class 소셜_식별자로_조회하거나_가입시킨다 {

        @Test
        void 기존_사용자면_그대로_반환하고_신규가_아니다() {
            // given
            UUID id = UUID.randomUUID();
            User existing = mock(User.class);
            given(existing.getId()).willReturn(id);
            given(existing.getProvider()).willReturn("kakao");
            given(existing.getEmail()).willReturn("user@example.com");
            given(userRepository.findByProviderAndProviderUserId("kakao", "kakao-123"))
                    .willReturn(Optional.of(existing));

            // when
            UserSummary summary = userService.findOrCreate("kakao", "kakao-123", "user@example.com");

            // then
            assertThat(summary.id()).isEqualTo(id);
            assertThat(summary.isNewUser()).isFalse();
        }

        @Test
        void 없는_사용자면_저장하고_신규로_표시한다() {
            // given
            UUID id = UUID.randomUUID();
            User saved = mock(User.class);
            given(saved.getId()).willReturn(id);
            given(saved.getProvider()).willReturn("google");
            given(saved.getEmail()).willReturn("new@example.com");
            given(userRepository.findByProviderAndProviderUserId("google", "google-456"))
                    .willReturn(Optional.empty());
            given(userRepository.save(org.mockito.ArgumentMatchers.any(User.class))).willReturn(saved);

            // when
            UserSummary summary = userService.findOrCreate("google", "google-456", "new@example.com");

            // then
            assertThat(summary.id()).isEqualTo(id);
            assertThat(summary.isNewUser()).isTrue();
        }
    }
}
