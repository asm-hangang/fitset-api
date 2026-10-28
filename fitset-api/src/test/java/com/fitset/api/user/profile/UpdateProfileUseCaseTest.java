package com.fitset.api.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateProfileUseCaseTest {

    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks UpdateProfileUseCase updateProfileUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_자기_프로필을_수정할_수_있다 {

        @Test
        void 조회한_프로필에_새_값이_적용된다() {
            // given
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            given(userProfileRepository.getMyProfile(loginUserId)).willReturn(profile);
            LocalDate newBirthDate = LocalDate.of(2000, 1, 1);
            BigDecimal newHeight = new BigDecimal("180.0");

            // when
            updateProfileUseCase.execute(new UpdateProfileUseCase.Input(loginUserId, "새닉네임",
                    "https://cdn.fitset.app/profiles/p2.webp", Gender.FEMALE, newBirthDate, newHeight,
                    WorkoutGoal.STRENGTH, Level.ADVANCED));

            // then
            assertThat(profile.getNickname()).isEqualTo("새닉네임");
            assertThat(profile.getProfileImageUrl()).isEqualTo("https://cdn.fitset.app/profiles/p2.webp");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(newBirthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo(newHeight);
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.STRENGTH);
            assertThat(profile.getLevel()).isEqualTo(Level.ADVANCED);
        }
    }
}
