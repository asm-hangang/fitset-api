package com.fitset.api.user.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetSettingUseCaseTest {

    @Mock UserSettingRepository userSettingRepository;
    @InjectMocks GetSettingUseCase getSettingUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_설정을_조회할_수_있다 {

        @Test
        void 설정이_없으면_기본값을_돌려주고_저장하지_않는다() {
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.empty());

            GetSettingUseCase.Output output = getSettingUseCase.execute(new GetSettingUseCase.Input(loginUserId));

            assertThat(output.restEndNotificationEnabled()).isTrue();
            assertThat(output.likeNotificationEnabled()).isTrue();
            assertThat(output.commentNotificationEnabled()).isTrue();
            assertThat(output.followNotificationEnabled()).isTrue();
            assertThat(output.defaultRest()).isEqualTo(90);
            verify(userSettingRepository, never()).save(any());
        }

        @Test
        void 설정이_있으면_저장된_값이_그대로_붙는다() {
            // given
            UserSetting setting = UserSetting.defaultOf(loginUserId);
            setting.apply(false, true, false, true, 120);
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(setting));

            // when
            GetSettingUseCase.Output output = getSettingUseCase.execute(new GetSettingUseCase.Input(loginUserId));

            // then
            assertThat(output.restEndNotificationEnabled()).isFalse();
            assertThat(output.likeNotificationEnabled()).isTrue();
            assertThat(output.commentNotificationEnabled()).isFalse();
            assertThat(output.followNotificationEnabled()).isTrue();
            assertThat(output.defaultRest()).isEqualTo(120);
        }
    }
}
