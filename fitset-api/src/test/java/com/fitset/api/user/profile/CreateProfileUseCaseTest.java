package com.fitset.api.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CreateProfileUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks CreateProfileUseCase createProfileUseCase;

    private final UUID loginUserId = UUID.randomUUID();
    private final BigDecimal weight = new BigDecimal("72.50");

    private CreateProfileUseCase.Input 입력() {
        return new CreateProfileUseCase.Input(loginUserId, UserProfileFixture.NICKNAME,
                UserProfileFixture.PROFILE_IMAGE_URL, Gender.MALE, UserProfileFixture.BIRTH_DATE,
                UserProfileFixture.HEIGHT, weight, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    @Nested
    class 사용자는_프로필을_처음_한_번_만들_수_있다 {

        @Test
        void 이미_프로필이_있으면_PROFILE_ALREADY_EXISTS_예외이고_아무것도_저장하지_않는다() {
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(true);

            assertThatThrownBy(() -> createProfileUseCase.execute(입력()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_ALREADY_EXISTS);
            verify(userProfileRepository, never()).save(any());
            verify(bodyWeightHistoryRepository, never()).save(any());
        }

        @Test
        void 처음이면_첫_체중_기록과_함께_저장하고_프로필_id_를_돌려준다() {
            // given
            UUID profileId = UUID.randomUUID();
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.save(any())).willAnswer(invocation -> {
                UserProfile profile = invocation.getArgument(0);
                ReflectionTestUtils.setField(profile, "id", profileId);
                return profile;
            });

            // when
            CreateProfileUseCase.Output output = createProfileUseCase.execute(입력());

            // then
            assertThat(output.profileId()).isEqualTo(profileId);
            ArgumentCaptor<UserProfile> profileCaptor = ArgumentCaptor.forClass(UserProfile.class);
            verify(userProfileRepository).save(profileCaptor.capture());
            assertThat(profileCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(profileCaptor.getValue().getNickname()).isEqualTo(UserProfileFixture.NICKNAME);
            ArgumentCaptor<BodyWeightHistory> historyCaptor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(historyCaptor.getValue().getWeight()).isEqualByComparingTo(weight);
        }
    }
}
