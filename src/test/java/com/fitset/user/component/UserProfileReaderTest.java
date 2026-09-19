package com.fitset.user.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.user.repository.UserProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserProfileReaderTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    UserProfileRepository userProfileRepository;

    @InjectMocks
    UserProfileReader userProfileReader;

    @Nested
    class 프로필을_사용자_식별자로_읽는다 {

        @Test
        void 프로필이_있으면_도메인으로_바꿔_반환한다() {
            // given
            given(userProfileRepository.findByUserId(USER_ID))
                    .willReturn(Optional.of(UserProfileFixture.profileEntity(USER_ID)));

            // when & then
            assertThat(userProfileReader.read(USER_ID).nickname()).isEqualTo(UserProfileFixture.NICKNAME);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> userProfileReader.read(USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }
    }

    @Nested
    class 로그인_응답이_온보딩_완료_여부를_묻는다 {

        @Test
        void 프로필이_있으면_true() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(true);

            // when & then
            assertThat(userProfileReader.exists(USER_ID)).isTrue();
        }

        @Test
        void 프로필이_없으면_false() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(false);

            // when & then
            assertThat(userProfileReader.exists(USER_ID)).isFalse();
        }
    }
}
