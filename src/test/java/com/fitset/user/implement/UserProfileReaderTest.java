package com.fitset.user.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.dto.UserProfileRequest;
import com.fitset.user.repository.UserProfileRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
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

    private static UserProfile 프로필() {
        return UserProfile.create(USER_ID, new UserProfileRequest(
                "헬창러", "https://cdn.fitset.app/profiles/p1.webp", Gender.MALE, LocalDate.of(1998, 3, 21),
                new BigDecimal("175.5"), WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE));
    }

    @Nested
    class 프로필을_사용자_식별자로_읽는다 {

        @Test
        void 프로필이_있으면_반환한다() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필()));

            // when & then
            assertThat(userProfileReader.read(USER_ID).getNickname()).isEqualTo("헬창러");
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
}
