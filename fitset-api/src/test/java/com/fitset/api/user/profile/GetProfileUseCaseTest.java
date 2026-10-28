package com.fitset.api.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GetProfileUseCaseTest {

    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks GetProfileUseCase getProfileUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_자기_프로필을_조회할_수_있다 {

        @Test
        void 저장된_프로필의_값이_그대로_붙는다() {
            // given
            UUID profileId = UUID.randomUUID();
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            ReflectionTestUtils.setField(profile, "id", profileId);
            given(userProfileRepository.getMyProfile(loginUserId)).willReturn(profile);

            // when
            GetProfileUseCase.Output output = getProfileUseCase.execute(new GetProfileUseCase.Input(loginUserId));

            // then
            assertThat(output.id()).isEqualTo(profileId);
            assertThat(output.nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(output.profileImageUrl()).isEqualTo(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(output.gender()).isEqualTo(Gender.MALE);
            assertThat(output.birthDate()).isEqualTo(UserProfileFixture.BIRTH_DATE);
            assertThat(output.height()).isEqualByComparingTo(UserProfileFixture.HEIGHT);
            assertThat(output.workoutGoal()).isEqualTo(WorkoutGoal.HYPERTROPHY);
            assertThat(output.level()).isEqualTo(Level.INTERMEDIATE);
        }
    }
}
