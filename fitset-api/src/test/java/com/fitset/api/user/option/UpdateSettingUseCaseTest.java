package com.fitset.api.user.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateSettingUseCaseTest {

    @Mock UserSettingRepository userSettingRepository;
    @InjectMocks UpdateSettingUseCase updateSettingUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    private UpdateSettingUseCase.Input 입력(int defaultRest) {
        return new UpdateSettingUseCase.Input(loginUserId, false, true, false, true, defaultRest);
    }

    @Nested
    class 사용자는_설정을_바꿀_수_있다 {

        @Test
        void 설정이_없으면_기본_설정을_만들어_저장한_뒤_새_값을_적용한다() {
            // given
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.empty());
            given(userSettingRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            updateSettingUseCase.execute(입력(120));

            // then
            ArgumentCaptor<UserSetting> captor = ArgumentCaptor.forClass(UserSetting.class);
            verify(userSettingRepository).save(captor.capture());
            UserSetting saved = captor.getValue();
            assertThat(saved.getUserId()).isEqualTo(loginUserId);
            assertThat(saved.isRestEndNotificationEnabled()).isFalse();
            assertThat(saved.isLikeNotificationEnabled()).isTrue();
            assertThat(saved.isCommentNotificationEnabled()).isFalse();
            assertThat(saved.isFollowNotificationEnabled()).isTrue();
            assertThat(saved.getDefaultRest()).isEqualTo(120);
        }

        @Test
        void 설정이_있으면_그_설정에_새_값을_적용하고_따로_저장하지_않는다() {
            // given
            UserSetting setting = UserSetting.defaultOf(loginUserId);
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(setting));

            // when
            updateSettingUseCase.execute(입력(120));

            // then
            assertThat(setting.isRestEndNotificationEnabled()).isFalse();
            assertThat(setting.isCommentNotificationEnabled()).isFalse();
            assertThat(setting.getDefaultRest()).isEqualTo(120);
            verify(userSettingRepository, never()).save(any());
        }

        @Test
        void 기본_휴식_시간이_범위를_벗어나면_INVALID_REQUEST_예외() {
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(UserSetting.defaultOf(loginUserId)));

            assertThatThrownBy(() -> updateSettingUseCase.execute(입력(601)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
