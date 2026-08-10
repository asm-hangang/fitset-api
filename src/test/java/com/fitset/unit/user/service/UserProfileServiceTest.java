package com.fitset.unit.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.dto.UserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.service.UserProfileService;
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
class UserProfileServiceTest {

    @Mock
    UserProfileRepository userProfileRepository;

    @InjectMocks
    UserProfileService userProfileService;

    private static final UUID USER_ID = UUID.randomUUID();

    private static UserProfileRequest 요청(String nickname) {
        return new UserProfileRequest(nickname, "https://cdn.fitset.app/profiles/p1.webp", Gender.MALE,
                LocalDate.of(1998, 3, 21), new BigDecimal("175.5"), WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    private static UserProfile 프로필(UUID userId, String nickname) {
        return UserProfile.create(userId, nickname, "https://cdn.fitset.app/profiles/p1.webp", Gender.MALE,
                LocalDate.of(1998, 3, 21), new BigDecimal("175.5"), WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    @Nested
    class 사용자는_내_프로필을_조회할_수_있다 {

        @Test
        void 프로필이_있으면_응답으로_변환해_반환한다() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필(USER_ID, "헬창러")));

            // when
            UserProfileResponse response = userProfileService.getProfile(USER_ID);

            // then
            assertThat(response.nickname()).isEqualTo("헬창러");
            assertThat(response.gender()).isEqualTo(Gender.MALE);
            assertThat(response.heightCm()).isEqualByComparingTo(new BigDecimal("175.5"));
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> userProfileService.getProfile(USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_온보딩에서_프로필을_생성할_수_있다 {

        @Test
        void 프로필이_없으면_저장하고_응답을_반환한다() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(false);
            given(userProfileRepository.save(any(UserProfile.class))).willReturn(프로필(USER_ID, "헬창러"));

            // when
            UserProfileResponse response = userProfileService.createProfile(USER_ID, 요청("헬창러"));

            // then
            assertThat(response.nickname()).isEqualTo("헬창러");
        }

        @Test
        void 이미_프로필이_있으면_PROFILE_ALREADY_EXISTS_예외() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(true);

            // when & then
            assertThatThrownBy(() -> userProfileService.createProfile(USER_ID, 요청("헬창러")))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_ALREADY_EXISTS);
        }
    }

    @Nested
    class 사용자는_프로필을_수정할_수_있다 {

        @Test
        void 프로필이_있으면_교체하고_응답을_반환한다() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필(USER_ID, "헬창러")));

            // when
            UserProfileResponse response = userProfileService.replaceProfile(USER_ID, 요청("벌크왕"));

            // then
            assertThat(response.nickname()).isEqualTo("벌크왕");
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            // given
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> userProfileService.replaceProfile(USER_ID, 요청("벌크왕")))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }
    }

    @Nested
    class 로그인_응답의_온보딩_완료_여부를_판정할_수_있다 {

        @Test
        void 프로필이_있으면_true를_반환한다() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(true);

            // when & then
            assertThat(userProfileService.existsByUserId(USER_ID)).isTrue();
        }

        @Test
        void 프로필이_없으면_false를_반환한다() {
            // given
            given(userProfileRepository.existsByUserId(USER_ID)).willReturn(false);

            // when & then
            assertThat(userProfileService.existsByUserId(USER_ID)).isFalse();
        }
    }
}
