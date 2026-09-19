package com.fitset.user.component;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserProfileValidatorTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    UserProfileRepository userProfileRepository;

    @InjectMocks
    UserProfileValidator userProfileValidator;

    @Nested
    class 프로필이_이미_있는지_확인한다 {

        @Test
        void 이미_있으면_PROFILE_ALREADY_EXISTS_예외() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(true);

            // when & then
            assertThatThrownBy(() -> userProfileValidator.verifyNotExists(USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_ALREADY_EXISTS);
        }

        @Test
        void 없으면_통과한다() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(false);

            // when & then
            assertThatCode(() -> userProfileValidator.verifyNotExists(USER_ID)).doesNotThrowAnyException();
        }
    }
}
