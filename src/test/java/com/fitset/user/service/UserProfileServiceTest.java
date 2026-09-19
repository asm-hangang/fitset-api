package com.fitset.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.user.component.UserProfileManager;
import com.fitset.user.component.UserProfileReader;
import com.fitset.user.component.UserProfileValidator;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.domain.UserProfile;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    UserProfileReader userProfileReader;

    @Mock
    UserProfileManager userProfileManager;

    @Mock
    UserProfileValidator userProfileValidator;

    @InjectMocks
    UserProfileService userProfileService;

    @Nested
    class 사용자는_내_프로필을_조회할_수_있다 {

        @Test
        void 프로필이_있으면_그대로_돌려준다() {
            // given
            UserProfile profile = UserProfileFixture.profile(USER_ID);
            given(userProfileReader.read(USER_ID)).willReturn(profile);

            // when & then
            assertThat(userProfileService.getProfile(USER_ID)).isSameAs(profile);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            // given
            given(userProfileReader.read(USER_ID))
                    .willThrow(new BusinessException(ErrorCode.PROFILE_NOT_FOUND));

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
        void 중복이_아니면_저장하고_만들어진_식별자를_돌려준다() {
            // given
            NewUserProfile newProfile = UserProfileFixture.newProfile(USER_ID);
            UUID created = UUID.randomUUID();
            given(userProfileManager.save(newProfile)).willReturn(created);

            // when & then
            assertThat(userProfileService.createProfile(newProfile)).isEqualTo(created);
        }

        @Test
        void 이미_프로필이_있으면_PROFILE_ALREADY_EXISTS_예외이고_저장하지_않는다() {
            // given
            willThrow(new BusinessException(ErrorCode.PROFILE_ALREADY_EXISTS))
                    .given(userProfileValidator).verifyNotExists(USER_ID);

            // when & then
            assertThatThrownBy(() -> userProfileService.createProfile(UserProfileFixture.newProfile(USER_ID)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_ALREADY_EXISTS);
            then(userProfileManager).should(never()).save(any());
        }
    }

    @Nested
    class 사용자는_프로필을_수정할_수_있다 {

        @Test
        void 프로필을_통째로_교체한다() {
            // given
            NewUserProfile newProfile = UserProfileFixture.newProfile(USER_ID, "벌크왕");

            // when
            userProfileService.updateProfile(USER_ID, newProfile);

            // then
            then(userProfileManager).should().update(USER_ID, newProfile);
        }
    }
}
